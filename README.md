# 校园二手交易平台（CampusTrade）

基于 **Java SE + MySQL 8 + 原生 JDBC** 的校园二手教材/闲置交易平台，按《Java 程序设计》课程综合实训方案实现。以**控制台程序**为主体（方案要求），另附 Vue 3 + JDK 内置 HttpServer 的 Web 扩展用于效果演示。

## 一、环境要求

- JDK 17+（开发使用 JDK 25.0.4.1）
- MySQL 8.0（开发使用 8.0.46）
- 依赖（已放 `lib/` 手动导入，不使用 Maven/Gradle）：
  - `mysql-connector-j-26.10.0.jar`
  - `junit-platform-console-standalone-1.10.2.jar`

## 二、快速开始（PowerShell）

### 1. 初始化数据库

```powershell
# 若 mysql 未加入 PATH，用完整路径
$mysql = "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"
Get-Content sql\campus_trade.sql -Raw | & $mysql -u root -p --default-character-set=utf8mb4
```

创建 `campus_trade` 库及 **5 张表**：`users` / `categories` / `products` / `orders` / `wallet_log`（资金流水）。
预置账号：`admin / 123456`（管理员）、`seller / 123456`（卖家，初始余额 100 元），以及 5 个分类、8 件商品。
**新注册用户余额默认为 0，需先充值再购买。**

### 2. 配置数据库连接

将示例配置复制为本地配置并修改密码：

```powershell
Copy-Item src\db.properties.example src\db.properties
notepad src\db.properties
```

> `src/db.properties` 已加入 `.gitignore`，不会上传真实密码。

### 3. 编译与运行（控制台主体）

```powershell
javac -encoding UTF-8 -cp "lib/*" -d out (Get-ChildItem -Recurse src -Filter *.java).FullName
Copy-Item src\db.properties out\
java -Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -cp "out;lib/mysql-connector-j-26.10.0.jar" com.campus.trade.Main
```

也可在 IntelliJ IDEA 中直接运行 `com.campus.trade.Main`（把 `src` 标记为 Sources，或将 `src/db.properties` 放入编译输出目录；如修改过代码先 **Build → Rebuild Project**）。

## 三、JUnit 测试

测试使用独立库 `campus_trade_test`（测试类通过系统属性 `db.url` 自动切换，**不会污染正式库**），商品测试注入内存 DAO。

```powershell
# 执行测试库初始化脚本（含 CREATE DATABASE campus_trade_test）
Get-Content sql\campus_trade_test.sql -Raw | & $mysql -u root -p --default-character-set=utf8mb4

javac -encoding UTF-8 -cp "out;lib/*" -d test_out (Get-ChildItem -Recurse test -Filter *.java).FullName
java -jar lib/junit-platform-console-standalone-1.10.2.jar execute `
  -cp "out;test_out;lib/mysql-connector-j-26.10.0.jar" --scan-classpath --details=summary
```

共 **20 个测试用例**（`UserServiceTest` 6 + `ProductServiceTest` 7 + `OrderServiceTest` 7），覆盖正常/边界/异常场景，预期 20/20 通过。

## 四、Web 扩展（可选演示）

```powershell
# 终端 1：后端 API（端口 8080）
java -Dfile.encoding=UTF-8 -cp "out;lib/mysql-connector-j-26.10.0.jar" com.campus.trade.api.ApiServer 8080

# 终端 2：前端（首次需 npm install）
cd web
npm install
npm run dev
```

浏览器访问终端提示的本地地址（默认 `http://localhost:5173` 或 `http://localhost:5180`）。

## 五、功能概览

- **用户与权限**：注册/登录/退出/改密；管理员查看用户、冻结/解冻；账户充值与资金明细
- **商品管理**：发布（二手价 + 选填原价）、修改、上下架、删除（有关联订单禁止物理删除，只能下架）；付费 5 元置顶（不可退不可撤销，默认排第一并高亮）
- **查询**：关键词、分类、价格区间筛选，Comparator 价格排序、时间排序（不使用 Stream）
- **订单交易**：下单（禁止自购、防重复购买、余额与库存校验）→ 货款进平台托管 → 卖家确认分账（0.6% 手续费向下取整到分，卖家得 99.4%）或买家取消全额退款并回补库存
- **统计与资金**：成交总额与分类统计（BigDecimal 精度）、6 类资金流水记录

## 六、关键设计

- **分层架构**：`Model` / `DAO` / `Service` / `UI` 四层，UI 只调 Service 不直连 DAO，Service 不写 SQL
- **防超卖双保险**：下单事务内先 `SELECT ... FOR UPDATE` 锁定商品行，再执行条件更新 `WHERE stock>=qty AND status='ONSALE'`；加锁顺序固定（先商品行后余额行）防死锁
- **事务一致性**：`setAutoCommit(false)` + `READ COMMITTED`，DAO 提供带 `Connection` 重载方法共享同一事务，异常 `rollback`、finally 恢复 `autoCommit`
- **策略模式**：`FeeStrategy` 接口与 `PercentFeeStrategy` 实现计算手续费；`ProductDao` 接口 + JDBC/内存双实现解耦数据访问
- **状态机**：`OrderStatus.canTransitionTo` 集中控制订单流转（`PENDING` → `DONE`/`CANCELLED`，终态不可逆）
- **密码安全**：`PBKDF2WithHmacSHA256` + 16 字节随机盐 + 10 万次迭代，定长比较防时序攻击
- **幂等**：UUID 订单号 + 数据库 `UNIQUE` 约束

## 七、目录结构

```text
src/com/campus/trade/
├── Main.java              控制台入口
├── model/                 User / Product / Order / Category + 3 个枚举
├── dao/                   ProductDao 接口 + Jdbc/Memory 实现、JdbcUserDao、JdbcOrderDao、WalletDao
├── service/               UserService / ProductService / OrderService + FeeStrategy 策略
├── ui/                    ConsoleMenu / InputUtil
├── exception/             BusinessException / AuthException / InvalidInputException
├── util/                  DBUtil / PasswordUtil
└── api/                   ApiServer / Json（Web 扩展用）
test/com/campus/trade/     3 个 JUnit 测试类
sql/                       campus_trade.sql（正式库） / campus_trade_test.sql（测试库）
lib/                       JDBC 与 JUnit 依赖 jar
docs/                      需求分析 / 系统设计 / 测试报告 / 实训总结
web/                       Vue3 + Element Plus 前端（扩展）
```
