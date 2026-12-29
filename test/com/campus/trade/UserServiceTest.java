package com.campus.trade.test;

import com.campus.trade.exception.AuthException;
import com.campus.trade.exception.BusinessException;
import com.campus.trade.model.User;
import com.campus.trade.service.UserService;
import org.junit.jupiter.api.*;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** 用户业务测试：4 个有效用例（正常注册、重复注册、正确登录、错误密码） */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class UserServiceTest {
    static { System.setProperty("db.url", "jdbc:mysql://localhost:3306/campus_trade_test?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true"); }  // 测试隔离：使用独立测试库
    private static final UserService service = new UserService();
    private static String testUser;

    @BeforeAll
    static void setup() { testUser = "u" + UUID.randomUUID().toString().substring(0, 8); }

    @Test @Order(1) @DisplayName("B01 正常注册")
    void testRegisterSuccess() {
        long id = service.register(testUser, "123456");
        assertTrue(id > 0, "注册应返回自增ID");
    }

    @Test @Order(2) @DisplayName("B02 重复注册被拒绝")
    void testDuplicateRegister() {
        assertThrows(BusinessException.class, () -> service.register(testUser, "123456"));
    }

    @Test @Order(3) @DisplayName("B03 正确登录")
    void testLoginSuccess() {
        User u = service.login(testUser, "123456");
        assertNotNull(u);
        assertEquals(testUser, u.getUsername());
    }

    @Test @Order(4) @DisplayName("B04 错误密码被拒绝")
    void testWrongPassword() {
        assertThrows(AuthException.class, () -> service.login(testUser, "wrongpwd"));
    }

    @Test @Order(5) @DisplayName("边界：用户名过短")
    void testShortUsername() {
        assertThrows(BusinessException.class, () -> service.register("a", "123456"));
    }

    @Test @Order(6) @DisplayName("边界：密码过短")
    void testShortPassword() {
        assertThrows(BusinessException.class, () -> service.register("validname", "123"));
    }
}
