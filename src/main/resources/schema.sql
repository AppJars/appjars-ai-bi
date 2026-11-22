-- Trailhead Supply sample business (application tables, not AppJars tables).
-- Run by Spring Boot's SQL initialisation before Hibernate starts; Hibernate's ddl-auto=update only
-- manages the AppJars entities and leaves these tables alone.

CREATE TABLE IF NOT EXISTS product_category (
    id   INT          NOT NULL PRIMARY KEY,
    name VARCHAR(100) NOT NULL
);

CREATE TABLE IF NOT EXISTS product (
    id          INT            NOT NULL PRIMARY KEY,
    name        VARCHAR(200)   NOT NULL,
    category_id INT            NOT NULL REFERENCES product_category (id),
    unit_price  DECIMAL(10, 2) NOT NULL
);

CREATE TABLE IF NOT EXISTS customer (
    id         INT          NOT NULL PRIMARY KEY,
    name       VARCHAR(200) NOT NULL,
    email      VARCHAR(200) NOT NULL,
    country    VARCHAR(100) NOT NULL,
    city       VARCHAR(100) NOT NULL,
    created_at DATE         NOT NULL
);

CREATE TABLE IF NOT EXISTS orders (
    id          INT            NOT NULL PRIMARY KEY,
    customer_id INT            NOT NULL REFERENCES customer (id),
    order_date  DATE           NOT NULL,
    status      VARCHAR(20)    NOT NULL,
    total       DECIMAL(12, 2) NOT NULL
);

CREATE TABLE IF NOT EXISTS order_item (
    id         INT            NOT NULL PRIMARY KEY,
    order_id   INT            NOT NULL REFERENCES orders (id),
    product_id INT            NOT NULL REFERENCES product (id),
    quantity   INT            NOT NULL,
    unit_price DECIMAL(10, 2) NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_orders_date ON orders (order_date);
CREATE INDEX IF NOT EXISTS idx_order_item_order ON order_item (order_id);
