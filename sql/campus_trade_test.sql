-- 校园二手交易平台 - 数据库脚本（MySQL 8.0）
-- 四张表：users / categories / products / orders

CREATE DATABASE IF NOT EXISTS campus_trade_test;
USE campus_trade_test;

DROP TABLE IF EXISTS orders;
DROP TABLE IF EXISTS products;
DROP TABLE IF EXISTS categories;
DROP TABLE IF EXISTS users;

CREATE TABLE users (
  user_id       BIGINT PRIMARY KEY AUTO_INCREMENT,
  username      VARCHAR(50) NOT NULL UNIQUE COMMENT '用户名唯一',
  password_hash VARCHAR(100) NOT NULL COMMENT 'PBKDF2加盐哈希',
  salt          VARCHAR(32) NOT NULL COMMENT '随机盐',
  role          VARCHAR(10) NOT NULL DEFAULT 'USER' COMMENT 'USER/ADMIN',
  balance       DECIMAL(10,2) NOT NULL DEFAULT 0.00 CHECK(balance>=0),
  status        VARCHAR(10) NOT NULL DEFAULT 'NORMAL',
  create_time   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE categories (
  category_id   BIGINT PRIMARY KEY AUTO_INCREMENT,
  name          VARCHAR(50) NOT NULL UNIQUE COMMENT '分类名',
  description   VARCHAR(200)
);

CREATE TABLE products (
  product_id    BIGINT PRIMARY KEY AUTO_INCREMENT,
  seller_id     BIGINT NOT NULL,
  category_id   BIGINT NOT NULL,
  title         VARCHAR(100) NOT NULL,
  price         DECIMAL(10,2) NOT NULL CHECK(price>0) COMMENT '二手成交价',
  original_price DECIMAL(10,2) COMMENT '原始价格(全新价,选填)',
  stock         INT NOT NULL DEFAULT 1 CHECK(stock>=0),
  status        VARCHAR(10) NOT NULL DEFAULT 'ONSALE' COMMENT 'ONSALE/RESERVED/SOLD/OFFSHELF',
  topped        TINYINT NOT NULL DEFAULT 0 COMMENT '是否付费置顶(5元,不可退)',
  description   VARCHAR(500),
  create_time   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_seller (seller_id),
  INDEX idx_category (category_id),
  INDEX idx_title (title(20)),
  INDEX idx_price (price),
  FOREIGN KEY (seller_id) REFERENCES users(user_id),
  FOREIGN KEY (category_id) REFERENCES categories(category_id)
);

CREATE TABLE orders (
  order_id      BIGINT PRIMARY KEY AUTO_INCREMENT,
  order_no      VARCHAR(64) NOT NULL UNIQUE COMMENT 'UUID幂等',
  buyer_id      BIGINT NOT NULL,
  seller_id     BIGINT NOT NULL,
  product_id    BIGINT NOT NULL,
  quantity      INT NOT NULL DEFAULT 1 CHECK(quantity>=1),
  amount        DECIMAL(10,2) NOT NULL,
  fee           DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '平台手续费0.6%',
  status        VARCHAR(10) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING待确认/DONE已完成/CANCELLED已取消',
  create_time   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  finish_time   DATETIME DEFAULT NULL,
  INDEX idx_buyer (buyer_id),
  INDEX idx_seller (seller_id),
  INDEX idx_product (product_id),
  FOREIGN KEY (buyer_id) REFERENCES users(user_id),
  FOREIGN KEY (seller_id) REFERENCES users(user_id),
  FOREIGN KEY (product_id) REFERENCES products(product_id)
);

-- 资金流水表
CREATE TABLE wallet_log (
  log_id      BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id     BIGINT NOT NULL,
  amount      DECIMAL(10,2) NOT NULL COMMENT '正数收入/负数支出',
  type        VARCHAR(20) NOT NULL COMMENT 'RECHARGE/PAY/INCOME/FEE/TOP',
  remark      VARCHAR(100),
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_user (user_id),
  FOREIGN KEY (user_id) REFERENCES users(user_id)
);

-- 初始化管理员（密码123456的MD5加盐，salt=admin1234）
INSERT INTO users(user_id,username,password_hash,salt,role,balance,status)
VALUES (1,'admin','QX0xjKDZHV76W3DOFPeDkC+YyhuqgHSDqMq3/+1RiGE=','HH898DgcxY0CAwzxBR41tQ==','ADMIN',0.00,'NORMAL');

-- 初始化分类
INSERT INTO categories(category_id,name,description) VALUES
(1,'数码电子','手机、电脑、耳机等'),
(2,'教材图书','各类教材与书籍'),
(3,'生活用品','日用与家居'),
(4,'服饰鞋包','衣服鞋子箱包'),
(5,'运动户外','运动器材与户外装备');

-- 初始化演示用户（密码123456，salt=user12345）
INSERT INTO users(user_id,username,password_hash,salt,role,balance,status) VALUES
(2,'seller','QX0xjKDZHV76W3DOFPeDkC+YyhuqgHSDqMq3/+1RiGE=','HH898DgcxY0CAwzxBR41tQ==','USER',100.00,'NORMAL');

-- 初始化商品
INSERT INTO products(product_id,seller_id,category_id,title,price,original_price,stock,status,topped,description) VALUES
(1,2,1,'九成新无线蓝牙耳机',199.00,499.00,2,'ONSALE',0,'降噪耳机，仅用过数次'),
(2,2,1,'iPad Air 第五代',2200.00,4799.00,1,'ONSALE',0,'64G WiFi版，带保护壳'),
(3,2,2,'Java实用教程',35.00,65.00,5,'ONSALE',0,'教材，无笔记'),
(4,2,1,'华为 Mate80 手机',5099.00,6999.00,1,'ONSALE',0,'国行正品，九成新，配件齐全'),
(5,2,5,'二手电动车',1500.00,3299.00,1,'ONSALE',1,'续航正常，电池健康'),
(6,2,2,'考研笔记（全套）',80.00,NULL,3,'ONSALE',0,'手写笔记，数学+专业课');

-- 补充商品
INSERT INTO products(product_id,seller_id,category_id,title,price,original_price,stock,status,topped,description) VALUES
(7,2,3,'九成新电饭煲',68.00,199.00,1,'ONSALE',0,'容量3L，功能正常'),
(8,2,4,'电脑双肩包',55.00,159.00,1,'ONSALE',0,'15.6寸，九成新');

SELECT '=== 初始化完成 ===' AS msg;