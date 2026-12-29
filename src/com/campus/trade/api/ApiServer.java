package com.campus.trade.api;

import com.campus.trade.dao.JdbcUserDao;
import com.campus.trade.dao.WalletDao;
import com.campus.trade.exception.BusinessException;
import com.campus.trade.model.*;
import com.campus.trade.service.*;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.*;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** REST API：JDK 内置 HttpServer，把 Service 包成 HTTP 接口，供 Vue 前端调用 */
public class ApiServer {
    private final UserService userService = new UserService();
    private final ProductService productService = new ProductService();
    private final OrderService orderService = new OrderService();
    private final JdbcUserDao userDao = new JdbcUserDao();

    public void start(int port) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api", this::handle);
        server.setExecutor(null);
        server.start();
        System.out.println("API 服务已启动：http://localhost:" + port + "/api");
    }

    private void handle(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        String method = ex.getRequestMethod();
        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Object result;
        try { result = route(path, method, body, ex); }
        catch (Exception e) { result = Json.resp(false, null, e.getMessage() == null ? "服务器错误" : e.getMessage()); }
        byte[] bytes = Json.toJson(result).getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        ex.getResponseHeaders().set("Access-Control-Allow-Methods", "GET,POST,OPTIONS");
        ex.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
        if ("OPTIONS".equals(method)) { ex.sendResponseHeaders(204, -1); ex.close(); return; }
        ex.sendResponseHeaders(200, bytes.length);
        ex.getResponseBody().write(bytes); ex.close();
    }

    private Object route(String path, String method, String body, HttpExchange ex) {
        Map<String, String> q = parseQuery(ex.getRequestURI().getRawQuery());
        Map<String, Object> d = body.isEmpty() ? new HashMap<>() : Json.parseObject(body);

        if (path.equals("/api/books") && method.equals("GET")) {
            // 统一处理：关键词 + 分类 + 价格排序（只返回在售有库存商品）
            Long catId = q.get("categoryId") == null || q.get("categoryId").isEmpty()
                    ? null : Long.parseLong(q.get("categoryId"));
            List<Product> list = productService.search(q.get("keyword"), catId, null, null);
            String order = q.get("order");
            if (!"default".equals(order)) {
                boolean asc = !"desc".equals(order);
                list = productService.sortByPrice(list, asc);
            }
            List<Map<String, Object>> out = new ArrayList<>();
            for (Product p : list) out.add(productMap(p));
            return Json.resp(true, out, null);
        }
        if (path.equals("/api/books/sorted") && method.equals("GET")) {
            String order = q.get("order");
            List<Product> list = productService.search(q.get("keyword"), null, null, null);
            list = productService.sortByPrice(list, !"desc".equals(order));
            List<Map<String, Object>> out = new ArrayList<>();
            for (Product p : list) out.add(productMap(p));
            return Json.resp(true, out, null);
        }
        if (path.equals("/api/books") && method.equals("POST")) {
            long sellerId = ((Number) d.get("sellerId")).longValue();
            long cat = ((Number) d.get("categoryId")).longValue();
            BigDecimal price = new BigDecimal(String.valueOf(d.get("price")));
            Object orig = d.get("originalPrice");
            BigDecimal originalPrice = null;
            if (orig != null && !String.valueOf(orig).isEmpty()) {
                BigDecimal v = new BigDecimal(String.valueOf(orig));
                if (v.compareTo(BigDecimal.ZERO) > 0) originalPrice = v;  // 0 视为未填
            }
            long id = productService.publish(sellerId, cat, (String) d.get("title"), price, originalPrice,
                    ((Number) d.get("stock")).intValue(), (String) d.get("description"));
            // 发布时勾选"加曝光"：扣5元置顶
            Object topObj = d.get("topped");
            if (topObj instanceof Boolean && (Boolean) topObj) {
                productService.buyTop(sellerId, id);
            }
            return Json.resp(true, id, "发布成功");
        }
        if (path.equals("/api/books/mine") && method.equals("GET")) {
            List<Map<String, Object>> out = new ArrayList<>();
            for (Product p : productService.findBySeller(Long.parseLong(q.get("sellerId")))) out.add(productMap(p));
            return Json.resp(true, out, null);
        }
        // 修改自己的商品
        if (path.equals("/api/books/update") && method.equals("POST")) {
            long sellerId = ((Number) d.get("sellerId")).longValue();
            long productId = ((Number) d.get("productId")).longValue();
            boolean ok = productService.update(sellerId, productId, (String) d.get("title"),
                    new BigDecimal(String.valueOf(d.get("price"))), ((Number) d.get("stock")).intValue());
            return Json.resp(ok, null, ok ? "修改成功" : "修改失败");
        }
        // 删除自己的商品
        if (path.equals("/api/books/delete") && method.equals("POST")) {
            boolean ok = productService.delete(((Number) d.get("sellerId")).longValue(),
                                                ((Number) d.get("productId")).longValue());
            return Json.resp(ok, null, ok ? "删除成功" : "删除失败");
        }
        // 上下架
        if (path.equals("/api/books/status") && method.equals("POST")) {
            boolean ok = productService.changeStatus(((Number) d.get("sellerId")).longValue(),
                    ((Number) d.get("productId")).longValue(), ProductStatus.valueOf((String) d.get("status")));
            return Json.resp(ok, null, ok ? "状态更新成功" : "状态更新失败");
        }
        // 付费置顶（5元，不可退）
        if (path.equals("/api/books/top") && method.equals("POST")) {
            boolean ok = productService.buyTop(((Number) d.get("sellerId")).longValue(),
                                                ((Number) d.get("productId")).longValue());
            return Json.resp(ok, null, ok ? "置顶成功，已扣除5元" : "置顶失败");
        }
        // 置顶规则说明
        if (path.equals("/api/books/topRule") && method.equals("GET")) {
            return Json.resp(true, ProductService.topRule(), null);
        }
        // 商品详情
        if (path.equals("/api/books/detail") && method.equals("GET")) {
            Product p = productService.findById(Long.parseLong(q.get("productId")));
            return p == null ? Json.resp(false, null, "商品不存在") : Json.resp(true, productMap(p), null);
        }
        // 时间排序
        if (path.equals("/api/books/time") && method.equals("GET")) {
            List<Map<String, Object>> out = new ArrayList<>();
            for (Product p : productService.sortByTime(!"desc".equals(q.get("order")))) out.add(productMap(p));
            return Json.resp(true, out, null);
        }
        // 管理员：查看全部用户
        if (path.equals("/api/admin/users") && method.equals("GET")) {
            if (!isAdmin(q.get("adminId"))) throw new BusinessException("无管理员权限");
            List<Map<String, Object>> out = new ArrayList<>();
            for (User u : userDao.findAll()) out.add(userMap(u));
            return Json.resp(true, out, null);
        }
        // 管理员：冻结用户
        if (path.equals("/api/admin/freeze") && method.equals("POST")) {
            if (!isAdmin(d.get("adminId"))) throw new BusinessException("无管理员权限");
            String status = "FROZEN".equals(d.get("status")) ? "FROZEN" : "NORMAL";
            boolean ok = userService.freeze(((Number) d.get("userId")).longValue(), "FROZEN".equals(status));
            return Json.resp(ok, null, ok ? ("FROZEN".equals(status) ? "已冻结" : "已解冻") : "操作失败");
        }
        // 管理员：违规下架
        if (path.equals("/api/admin/offShelf") && method.equals("POST")) {
            if (!isAdmin(d.get("adminId"))) throw new BusinessException("无管理员权限");
            boolean ok = productService.adminOffShelf(((Number) d.get("productId")).longValue());
            return Json.resp(ok, null, ok ? "已下架" : "操作失败");
        }
        if (path.equals("/api/register") && method.equals("POST")) {
            long id = userService.register((String) d.get("username"), (String) d.get("password"));
            return Json.resp(true, id, "注册成功");
        }
        if (path.equals("/api/login") && method.equals("POST")) {
            User u = userService.login((String) d.get("username"), (String) d.get("password"));
            return Json.resp(true, userMap(u), "登录成功");
        }
        if (path.equals("/api/orders") && method.equals("POST")) {
            long buyerId = ((Number) d.get("buyerId")).longValue();
            List<Map<String, Object>> items = (List<Map<String, Object>>) d.get("items");
            if (items == null || items.isEmpty()) throw new BusinessException("购物车为空，无法下单");
            List<Map<String, Object>> out = new ArrayList<>();
            for (Map<String, Object> it : items) {
                Order o = orderService.createOrder(buyerId,
                        ((Number) it.get("productId")).longValue(), ((Number) it.get("quantity")).intValue());
                out.add(orderMap(o));
            }
            return Json.resp(true, out, "下单成功");
        }
        if (path.equals("/api/orders/mine") && method.equals("GET")) {
            List<Map<String, Object>> out = new ArrayList<>();
            for (Order o : orderService.myOrders(Long.parseLong(q.get("buyerId")))) out.add(orderMap(o));
            return Json.resp(true, out, null);
        }
        if (path.equals("/api/orders/sold") && method.equals("GET")) {
            List<Map<String, Object>> out = new ArrayList<>();
            for (Order o : orderService.soldOrders(Long.parseLong(q.get("sellerId")))) out.add(orderMap(o));
            return Json.resp(true, out, null);
        }
        if (path.equals("/api/orders/confirm") && method.equals("POST")) {
            boolean ok = orderService.confirm(((Number) d.get("sellerId")).longValue(), (String) d.get("orderNo"));
            return Json.resp(ok, null, ok ? "确认成功，货款已入账" : "确认失败");
        }
        if (path.equals("/api/orders/cancel") && method.equals("POST")) {
            boolean ok = orderService.cancel(((Number) d.get("buyerId")).longValue(), (String) d.get("orderNo"));
            return Json.resp(ok, null, ok ? "取消成功" : "取消失败");
        }
        if (path.equals("/api/stats") && method.equals("GET")) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("totalSales", orderService.totalSales().toPlainString());
            m.put("status", orderService.categoryReport());
            m.put("topBooks", new ArrayList<String>());
            return Json.resp(true, m, null);
        }
        // 账号列表（切换账号用，返回所有用户，不含密码）
        if (path.equals("/api/accounts") && method.equals("GET")) {
            // 返回所有账号：预设账号显示详细说明，自己注册的显示"普通账号"
            List<Map<String, Object>> out = new ArrayList<>();
            for (User u : userDao.findAll()) {
                String name = u.getUsername();
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("username", name);
                m.put("role", u.getRole().name());
                if ("admin".equals(name)) {
                    m.put("desc", "管理员\n密码：123456\n功能：查看用户、冻结、违规下架、平台统计");
                } else if ("seller".equals(name)) {
                    m.put("desc", "预设卖家\n密码：123456");
                } else {
                    m.put("desc", "普通账号");
                }
                out.add(m);
            }
            return Json.resp(true, out, null);
        }
        // 充值（模拟校园钱包充值，方便测试余额不足场景）
        if (path.equals("/api/recharge") && method.equals("POST")) {
            long uid = ((Number) d.get("userId")).longValue();
            BigDecimal amount = new BigDecimal(String.valueOf(d.get("amount")));
            userService.recharge(uid, amount);
            return Json.resp(true, userMap(userDao.findById(uid)), "充值成功");
        }
        // 余额明细（资金流水）
        if (path.equals("/api/wallet") && method.equals("GET")) {
            return Json.resp(true, userService.walletLogs(Long.parseLong(q.get("userId"))), null);
        }
        // 修改密码
        if (path.equals("/api/password") && method.equals("POST")) {
            boolean ok = userService.changePassword(((Number) d.get("userId")).longValue(),
                    (String) d.get("oldPwd"), (String) d.get("newPwd"));
            return Json.resp(ok, null, ok ? "修改成功" : "修改失败");
        }
        // 个人统计：我的商品数 + 我的消费
        if (path.equals("/api/stats/me") && method.equals("GET")) {
            long uid = Long.parseLong(q.get("userId"));
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("myProducts", productService.findBySeller(uid).size());
            m.put("myOrders", orderService.myOrders(uid).size());
            m.put("totalSales", orderService.totalSales().toPlainString());
            return Json.resp(true, m, null);
        }
        if (path.equals("/api/user") && method.equals("GET")) {
            User u = userDao.findById(Long.parseLong(q.get("id")));
            return u == null ? Json.resp(false, null, "用户不存在") : Json.resp(true, userMap(u), null);
        }
        return Json.resp(false, null, "未知接口：" + path);
    }

    /** 管理员权限校验 */
    private boolean isAdmin(Object adminId) {
        if (adminId == null) return false;
        long id;
        try {
            if (adminId instanceof Number) id = ((Number) adminId).longValue();
            else id = Long.parseLong(String.valueOf(adminId).trim());
        } catch (Exception e) { return false; }
        User u = userDao.findById(id);
        return u != null && u.getRole() == UserRole.ADMIN;
    }

    private Map<String, Object> productMap(Product p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("productId", p.getProductId()); m.put("bookId", p.getProductId());
        m.put("title", p.getTitle()); m.put("author", "");
        m.put("price", p.getPrice().toPlainString());
        m.put("originalPrice", (p.getOriginalPrice() == null || p.getOriginalPrice().compareTo(BigDecimal.ZERO) <= 0) ? "" : p.getOriginalPrice().toPlainString());
        m.put("stock", p.getStock()); m.put("status", p.getStatus().name());
        m.put("topped", p.isTopped());
        m.put("statusText", p.getStatus().getLabel());
        m.put("sellerId", p.getSellerId());
        User seller = userDao.findById(p.getSellerId());
        m.put("sellerName", seller == null ? "未知" : seller.getUsername());
        m.put("categoryId", p.getCategoryId());
        m.put("description", p.getDescription() == null ? "" : p.getDescription());
        return m;
    }

    private Map<String, Object> orderMap(Order o) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("orderId", o.getOrderId()); m.put("orderNo", o.getOrderNo());
        m.put("productId", o.getProductId()); m.put("bookId", o.getProductId());
        m.put("quantity", o.getQuantity()); m.put("amount", o.getAmount().toPlainString());
        m.put("fee", o.getFee() == null ? "0.00" : o.getFee().toPlainString());
        m.put("sellerIncome", o.sellerIncome().toPlainString());
        m.put("status", o.getStatus().name()); m.put("statusText", o.getStatus().getLabel());
        return m;
    }

    private Map<String, Object> userMap(User u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("userId", u.getUserId()); m.put("username", u.getUsername());
        m.put("role", u.getRole().name()); m.put("balance", u.getBalance().toPlainString());
        m.put("status", u.getStatus());
        return m;
    }

    private Map<String, String> parseQuery(String raw) {
        Map<String, String> m = new HashMap<>();
        if (raw == null) return m;
        for (String pair : raw.split("&")) {
            int i = pair.indexOf('=');
            if (i > 0) m.put(pair.substring(0, i), java.net.URLDecoder.decode(pair.substring(i + 1), StandardCharsets.UTF_8));
        }
        return m;
    }

    public static void main(String[] args) throws Exception {
        new ApiServer().start(args.length > 0 ? Integer.parseInt(args[0]) : 8080);
    }
}
