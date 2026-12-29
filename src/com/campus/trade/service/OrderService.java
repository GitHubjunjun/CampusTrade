package com.campus.trade.service;

import com.campus.trade.dao.*;
import com.campus.trade.exception.BusinessException;
import com.campus.trade.model.*;
import com.campus.trade.util.DBUtil;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

/** 订单业务：事务一致、禁止自购、防重复、状态同步 */
public class OrderService {
    private final JdbcUserDao userDao = new JdbcUserDao();
    private final JdbcOrderDao orderDao = new JdbcOrderDao();
    private final JdbcProductDao productDao = new JdbcProductDao();
    private final FeeStrategy feeStrategy;   // 手续费策略，可注入替换

    public OrderService() { this(new PercentFeeStrategy()); }
    public OrderService(FeeStrategy feeStrategy) { this.feeStrategy = feeStrategy; }

    /** 下单：创建待确认订单 + 预订商品，同一事务；禁止自购、防重复 */
    public Order createOrder(long buyerId, long productId, int qty) {
        if (qty <= 0) throw new BusinessException("购买数量必须大于 0");
        if (userDao.findById(buyerId) == null) throw new BusinessException("登录已失效，请重新登录");
        Product p = productDao.findById(productId);
        if (p == null) throw new BusinessException("商品不存在");
        if (p.getSellerId() == buyerId) throw new BusinessException("不能购买自己发布的商品");
        if (p.getStatus() != ProductStatus.ONSALE) throw new BusinessException("商品当前不可购买");
        if (p.getStock() < qty) throw new BusinessException("库存不足");
        if (orderDao.existsPurchased(buyerId, productId)) throw new BusinessException("请勿重复购买该商品");

        BigDecimal amount = p.getPrice().multiply(BigDecimal.valueOf(qty));
        Order o = new Order(UUID.randomUUID().toString(), buyerId, p.getSellerId(), productId, qty, amount);
        o.setFee(feeStrategy.feeOf(amount));

        try (Connection conn = DBUtil.getConnection()) {
            conn.setAutoCommit(false);
            conn.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            try {
                // 1) 悲观行锁锁定商品行（固定加锁顺序：先商品行后用户余额行，防死锁）
                Product locked = productDao.lockById(conn, productId);
                if (locked == null || locked.getStatus() != ProductStatus.ONSALE)
                    throw new BusinessException("商品不可购买");
                // 2) 原子条件更新扣库存（防超卖双保险）
                if (!productDao.reserve(conn, productId, qty)) throw new BusinessException("库存不足，预订失败");
                // 买家付款 → 平台托管（admin 账户代管），余额不足则回滚
                if (!userDao.updateBalance(conn, buyerId, amount.negate()))
                    throw new BusinessException("余额不足");
                userDao.updateBalance(conn, 1L, amount);   // user_id=1 管理员账户作平台托管
                new WalletDao().log(conn, buyerId, amount.negate(), "PAY", "购买商品：" + p.getTitle());
                orderDao.insert(conn, o);
                conn.commit();
            } catch (Exception e) {
                conn.rollback();
                if (e instanceof BusinessException) throw (BusinessException) e;
                throw new BusinessException("下单失败：" + e.getMessage());
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new BusinessException("获取连接失败：" + e.getMessage());
        }
        return o;
    }

    /** 卖家确认：订单完成 + 商品售出 + 货款入账卖家，同一事务 */
    public boolean confirm(long sellerId, String orderNo) {
        try (Connection conn = DBUtil.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Order o = orderDao.findByOrderNo(orderNo);
                if (o == null) throw new BusinessException("订单不存在");
                if (o.getSellerId() != sellerId) throw new BusinessException("只能确认自己卖出的订单");
                if (!o.getStatus().canTransitionTo(OrderStatus.DONE)) throw new BusinessException("当前状态不允许确认");
                orderDao.updateStatus(conn, o.getOrderId(), OrderStatus.DONE);
                Product p = productDao.findById(o.getProductId());
                if (p != null) productDao.updateStatus(conn, o.getProductId(), ProductStatus.SOLD);
                // 平台托管放款：卖家拿 99.4%，手续费 0.6% 进管理员账户
                BigDecimal fee = feeStrategy.feeOf(o.getAmount());
                BigDecimal income = o.getAmount().subtract(fee);
                if (!userDao.updateBalance(conn, 1L, o.getAmount().negate())) throw new BusinessException("平台托管出账失败");
                userDao.updateBalance(conn, o.getSellerId(), income);
                new WalletDao().log(conn, o.getSellerId(), income, "INCOME", "订单完成收入：" + p.getTitle());
                userDao.updateBalance(conn, 1L, fee);   // 手续费收益归管理员
                new WalletDao().log(conn, 1L, fee, "FEE", "订单手续费");
                conn.commit();
                return true;
            } catch (Exception e) {
                conn.rollback();
                if (e instanceof BusinessException) throw (BusinessException) e;
                throw new BusinessException("确认失败：" + e.getMessage());
            } finally { conn.setAutoCommit(true); }
        } catch (SQLException e) { throw new BusinessException("获取连接失败", e); }
    }

    /** 取消：订单取消 + 商品恢复在售 + 退款买家，同一事务 */
    public boolean cancel(long buyerId, String orderNo) {
        try (Connection conn = DBUtil.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Order o = orderDao.findByOrderNo(orderNo);
                if (o == null) throw new BusinessException("订单不存在");
                if (o.getBuyerId() != buyerId) throw new BusinessException("只能取消自己的订单");
                if (!o.getStatus().canTransitionTo(OrderStatus.CANCELLED)) throw new BusinessException("当前状态不允许取消");
                orderDao.updateStatus(conn, o.getOrderId(), OrderStatus.CANCELLED);
                productDao.release(conn, o.getProductId(), o.getQuantity());
                // 平台托管退款给买家
                if (!userDao.updateBalance(conn, 1L, o.getAmount().negate())) throw new BusinessException("平台托管出账失败");
                userDao.updateBalance(conn, o.getBuyerId(), o.getAmount());
                new WalletDao().log(conn, o.getBuyerId(), o.getAmount(), "REFUND", "订单取消退款");
                conn.commit();
                return true;
            } catch (Exception e) {
                conn.rollback();
                if (e instanceof BusinessException) throw (BusinessException) e;
                throw new BusinessException("取消失败：" + e.getMessage());
            } finally { conn.setAutoCommit(true); }
        } catch (SQLException e) { throw new BusinessException("获取连接失败", e); }
    }

    public List<Order> myOrders(long buyerId) { return orderDao.findByBuyer(buyerId); }
    public List<Order> soldOrders(long sellerId) { return orderDao.findBySeller(sellerId); }
    public BigDecimal totalSales() { return orderDao.totalSales(); }
    public List<String> categoryReport() { return orderDao.categoryReport(); }
}
