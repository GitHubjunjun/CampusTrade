package com.campus.trade.test;

import com.campus.trade.dao.MemoryProductDao;
import com.campus.trade.exception.BusinessException;
import com.campus.trade.model.Product;
import com.campus.trade.model.ProductStatus;
import com.campus.trade.service.ProductService;
import org.junit.jupiter.api.*;
import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** 商品业务测试：5 个有效用例（正常发布、非法价格、修改、无权限修改、搜索） */
public class ProductServiceTest {
    static { System.setProperty("db.url", "jdbc:mysql://localhost:3306/campus_trade_test?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true"); }  // 测试隔离：使用独立测试库
    private ProductService service;
    private long productId;

    @BeforeEach
    void setup() {
        service = new ProductService(new MemoryProductDao());
        productId = service.publish(1L, 1L, "九成新耳机", new BigDecimal("199.00"),
                                    new BigDecimal("499.00"), 2, "降噪耳机");
    }

    @Test @DisplayName("B05 正常发布")
    void testPublishSuccess() {
        Product p = service.findById(productId);
        assertNotNull(p);
        assertEquals("九成新耳机", p.getTitle());
        assertEquals(0, new BigDecimal("199.00").compareTo(p.getPrice()));
        assertEquals(0, new BigDecimal("499.00").compareTo(p.getOriginalPrice()));
        assertEquals(ProductStatus.ONSALE, p.getStatus());
    }

    @Test @DisplayName("B06 非法价格（0或负数）被拒绝")
    void testInvalidPrice() {
        assertThrows(BusinessException.class, () ->
            service.publish(1L, 1L, "低价商品", BigDecimal.ZERO, null, 1, ""));
        assertThrows(BusinessException.class, () ->
            service.publish(1L, 1L, "负价商品", new BigDecimal("-1"), null, 1, ""));
    }

    @Test @DisplayName("B07 修改商品")
    void testUpdate() {
        boolean ok = service.update(1L, productId, "全新耳机", new BigDecimal("180.00"), 3);
        assertTrue(ok);
        Product p = service.findById(productId);
        assertEquals("全新耳机", p.getTitle());
        assertEquals(0, new BigDecimal("180.00").compareTo(p.getPrice()));
    }

    @Test @DisplayName("B08 无权限修改他人商品")
    void testNoPermissionUpdate() {
        assertThrows(BusinessException.class, () ->
            service.update(2L, productId, "他人修改", new BigDecimal("100"), 1));
    }

    @Test @DisplayName("B09 关键词搜索")
    void testSearch() {
        List<Product> result = service.search("耳机", null, null, null);
        assertEquals(1, result.size());
        assertTrue(result.get(0).getTitle().contains("耳机"));
        // 无匹配关键词
        assertTrue(service.search("不存在的商品", null, null, null).isEmpty());
    }

    @Test @DisplayName("边界：价格区间筛选")
    void testPriceRange() {
        assertTrue(service.search(null, null, new BigDecimal("300"), null).isEmpty());
        assertEquals(1, service.search(null, null, new BigDecimal("100"), new BigDecimal("250")).size());
    }

    @Test @DisplayName("边界：Comparator 价格排序")
    void testSortByPrice() {
        service.publish(1L, 1L, "便宜商品", new BigDecimal("10"), null, 1, "");
        List<Product> asc = service.sortByPrice(service.findAll(), true);
        assertTrue(asc.get(0).getPrice().compareTo(asc.get(1).getPrice()) <= 0);
        List<Product> desc = service.sortByPrice(service.findAll(), false);
        assertTrue(desc.get(0).getPrice().compareTo(desc.get(1).getPrice()) >= 0);
    }
}
