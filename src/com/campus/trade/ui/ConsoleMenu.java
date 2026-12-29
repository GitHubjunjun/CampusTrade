package com.campus.trade.ui;

import com.campus.trade.exception.BusinessException;
import com.campus.trade.model.*;
import com.campus.trade.service.OrderService;
import com.campus.trade.service.ProductService;
import com.campus.trade.service.UserService;
import java.math.BigDecimal;
import java.util.List;

/** 控制台菜单：按角色渲染、异常友好提示，不含业务/SQL */
public class ConsoleMenu {
    private final UserService userService = new UserService();
    private final ProductService productService = new ProductService();
    private final OrderService orderService = new OrderService();
    private User current = null;

    public void run() {
        System.out.println("========== 校园二手交易平台 ==========");
        while (true) {
            try {
                render();
                int c = InputUtil.readInt("选择", 0, current == null ? 7 : (isAdmin() ? 23 : 21));
                if (c == 0) { System.out.println("再见！"); break; }
                handle(c);
            } catch (BusinessException e) {
                System.out.println("  [提示] " + e.getMessage());
            } catch (Exception e) {
                System.out.println("  [提示] 操作失败：" + e.getMessage());
            }
        }
    }

    private boolean isAdmin() { return current != null && current.getRole() == UserRole.ADMIN; }

    private void render() {
        System.out.println("\n------ 主菜单 ------");
        System.out.println("1.浏览商品  2.搜索商品  3.价格排序  4.按分类筛选  5.价格区间  0.退出");
        if (current == null) {
            System.out.println("6.注册  7.登录");
        } else {
            System.out.println("8.发布商品  9.我的商品  10.修改商品  11.删除商品  12.上下架");
            System.out.println("13.购买  14.我的订单  15.卖出的订单  16.确认订单  17.取消订单  18.修改密码");
            System.out.println("21.时间排序");
            if (isAdmin()) System.out.println("19.违规下架  20.平台统计  22.查看用户  23.查看全部商品");
        }
    }

    private void handle(int c) {
        switch (c) {
            case 1: show(productService.findAll()); break;
            case 2: show(productService.search(InputUtil.readLine("关键词："), null, null, null)); break;
            case 3: {
                boolean asc = "asc".equalsIgnoreCase(InputUtil.readLine("排序(asc/desc)："));
                show(productService.sortByPrice(productService.findAll(), asc)); break;
            }
            case 4: show(productService.search(null, Long.parseLong(InputUtil.readLine("分类ID：")), null, null)); break;
            case 5: {
                BigDecimal min = new BigDecimal(InputUtil.readLine("最低价："));
                BigDecimal max = new BigDecimal(InputUtil.readLine("最高价："));
                show(productService.search(null, null, min, max)); break;
            }
            case 6: register(); break;
            case 7: login(); break;
            case 8: publish(); break;
            case 9: show(productService.findBySeller(current.getUserId())); break;
            case 10: updateProduct(); break;
            case 11: productService.delete(current.getUserId(), Long.parseLong(InputUtil.readLine("商品ID："))); System.out.println("  已删除"); break;
            case 12: changeStatus(); break;
            case 13: buy(); break;
            case 14: showOrders(orderService.myOrders(current.getUserId())); break;
            case 15: showOrders(orderService.soldOrders(current.getUserId())); break;
            case 16: orderService.confirm(current.getUserId(), InputUtil.readLine("订单号：")); System.out.println("  已确认"); break;
            case 17: orderService.cancel(current.getUserId(), InputUtil.readLine("订单号：")); System.out.println("  已取消"); break;
            case 18: changePassword(); break;
            case 19: if (isAdmin()) { productService.adminOffShelf(Long.parseLong(InputUtil.readLine("商品ID："))); System.out.println("  已下架"); } break;
            case 20: if (isAdmin()) { System.out.println("  " + orderService.totalSales()); for (String s : orderService.categoryReport()) System.out.println("  " + s); } break;
            case 21: {
                boolean asc = "asc".equalsIgnoreCase(InputUtil.readLine("排序(asc/desc)："));
                show(productService.sortByTime(asc)); break;
            }
            case 22: if (isAdmin()) for (User u : userService.listUsers()) System.out.println("  " + u); break;
            case 23: if (isAdmin()) show(productService.findAll()); break;
            default: System.out.println("  无效选择");
        }
    }

    private void requireLogin() { if (current == null) throw new BusinessException("请先登录"); }

    private void register() {
        String u = InputUtil.readLine("用户名：");
        String p = InputUtil.readLine("密码：");
        long id = userService.register(u, p);
        System.out.println("  注册成功，ID=" + id);
    }

    private void login() {
        current = userService.login(InputUtil.readLine("用户名："), InputUtil.readLine("密码："));
        System.out.println("  欢迎 " + current.getUsername() + "（" + current.getRole() + "）");
    }

    private void changePassword() {
        requireLogin();
        boolean ok = userService.changePassword(current.getUserId(), InputUtil.readLine("原密码："), InputUtil.readLine("新密码："));
        System.out.println("  " + (ok ? "修改成功" : "修改失败"));
    }

    private void publish() {
        requireLogin();
        long cat = Long.parseLong(InputUtil.readLine("分类ID："));
        String title = InputUtil.readLine("书名：");
        BigDecimal price = InputUtil.decimal().read("二手价：");
        String origStr = InputUtil.readLine("原始价(全新价，选填直接回车)：");
        BigDecimal originalPrice = origStr.isEmpty() ? null : new BigDecimal(origStr);
        int stock = Integer.parseInt(InputUtil.readLine("库存："));
        long id = productService.publish(current.getUserId(), cat, title, price, originalPrice, stock, InputUtil.readLine("描述："));
        System.out.println("  发布成功，商品ID=" + id);
    }

    private void updateProduct() {
        requireLogin();
        long id = Long.parseLong(InputUtil.readLine("商品ID："));
        productService.update(current.getUserId(), id, InputUtil.readLine("新书名："), InputUtil.decimal().read("新价格："), Integer.parseInt(InputUtil.readLine("新库存：")));
        System.out.println("  修改成功");
    }

    private void changeStatus() {
        requireLogin();
        long id = Long.parseLong(InputUtil.readLine("商品ID："));
        String s = InputUtil.readLine("状态(ONSALE/OFFSHELF)：");
        productService.changeStatus(current.getUserId(), id, ProductStatus.valueOf(s.toUpperCase()));
        System.out.println("  更新成功");
    }

    private void buy() {
        requireLogin();
        Order o = orderService.createOrder(current.getUserId(), Long.parseLong(InputUtil.readLine("商品ID：")), Integer.parseInt(InputUtil.readLine("数量：")));
        System.out.println("  下单成功：" + o);
    }

    private void show(List<Product> list) {
        if (list.isEmpty()) { System.out.println("  暂无商品"); return; }
        for (Product p : list) System.out.println("  " + p);
    }

    private void showOrders(List<Order> list) {
        if (list.isEmpty()) { System.out.println("  暂无订单"); return; }
        for (Order o : list) System.out.println("  " + o);
    }
}
