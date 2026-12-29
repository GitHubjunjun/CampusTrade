package com.campus.trade.test;

import com.campus.trade.exception.BusinessException;
import com.campus.trade.model.Product;
import com.campus.trade.model.ProductStatus;
import com.campus.trade.service.OrderService;
import com.campus.trade.service.ProductService;
import org.junit.jupiter.api.*;
import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** 订单业务测试：6 个有效用例（正常购买、购买自己商品、重复购买、确认、取消、无效订单） */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class OrderServiceTest {
    static { System.setProperty("db.url", "jdbc:mysql://localhost:3306/campus_trade_test?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true"); }  // 测试隔离：使用独立测试库
    private static final OrderService orderService = new OrderService();
    private static final ProductService productService = new ProductService();
    private static long productId;
    private static String buyer, seller;
    private static String orderNo;

    @BeforeAll
    static void setup() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        seller = "s" + suffix;
        buyer = "b" + suffix;
        // 注册两个用户
        com.campus.trade.service.UserService us = new com.campus.trade.service.UserService();
        long sellerId = us.register(seller, "123456");
        long buyerId = us.register(buyer, "123456");
        // 新用户余额默认0，测试前充值（模拟用户先充值）
        com.campus.trade.dao.JdbcUserDao dao = new com.campus.trade.dao.JdbcUserDao();
        try (java.sql.Connection conn = com.campus.trade.util.DBUtil.getConnection()) {
            dao.updateBalance(conn, buyerId, new BigDecimal("1000.00"));
        } catch (Exception ignored) { }
        // 卖家发布商品
        productId = productService.publish(sellerId, 1L, "测试商品", new BigDecimal("50.00"),
                                           new BigDecimal("100.00"), 3, "测试用");
    }

    @Test @Order(1) @DisplayName("B10 正常购买")
    void testCreateOrder() {
        long buyerId = userId(buyer);
        com.campus.trade.model.Order o = orderService.createOrder(buyerId, productId, 1);
        assertNotNull(o);
        assertNotNull(o.getOrderNo());
        orderNo = o.getOrderNo();
        assertEquals(0, new BigDecimal("50.00").compareTo(o.getAmount()));
    }

    @Test @Order(2) @DisplayName("B11 购买自己商品被拒绝")
    void testBuyOwnProduct() {
        assertThrows(BusinessException.class, () ->
            orderService.createOrder(userId(seller), productId, 1));
    }

    @Test @Order(3) @DisplayName("边界：重复购买被拒绝")
    void testDuplicatePurchase() {
        assertThrows(BusinessException.class, () ->
            orderService.createOrder(userId(buyer), productId, 1));
    }

    @Test @Order(4) @DisplayName("边界：库存不足")
    void testInsufficientStock() {
        assertThrows(BusinessException.class, () ->
            orderService.createOrder(userId(buyer), productId, 100));
    }

    @Test @Order(5) @DisplayName("B12 卖家确认订单")
    void testConfirm() {
        assertNotNull(orderNo, "依赖前一个测试的订单号");
        assertTrue(orderService.confirm(userId(seller), orderNo));
    }

    @Test @Order(6) @DisplayName("B13 无效订单确认被拒绝")
    void testInvalidOrder() {
        assertThrows(BusinessException.class, () ->
            orderService.confirm(userId(seller), "not-exist-order"));
    }

    @Test @Order(7) @DisplayName("B14 取消订单")
    void testCancel() {
        com.campus.trade.service.UserService us = new com.campus.trade.service.UserService();
        long buyerId2 = us.register("c" + UUID.randomUUID().toString().substring(0, 8), "123456");
        try (java.sql.Connection conn = com.campus.trade.util.DBUtil.getConnection()) {
            new com.campus.trade.dao.JdbcUserDao().updateBalance(conn, buyerId2, new BigDecimal("1000.00"));
        } catch (Exception ignored) { }
        long pid = productService.publish(userId(seller), 1L, "待取消商品", new BigDecimal("30.00"), null, 2, "");
        com.campus.trade.model.Order o = orderService.createOrder(buyerId2, pid, 1);
        assertTrue(orderService.cancel(buyerId2, o.getOrderNo()));
        Product p = productService.findById(pid);
        assertEquals(ProductStatus.ONSALE, p.getStatus(), "取消后商品应恢复在售");
    }

    private long userId(String username) {
        return new com.campus.trade.dao.JdbcUserDao().findByUsername(username).getUserId();
    }
}
