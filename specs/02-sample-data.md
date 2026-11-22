# 02 — A sample business to analyse

## Goal
A BI tool needs data. Give the app a small, believable business database so every question and
chart has something to show on first start.

## The business
**Trailhead Supply** (fictional), an online shop selling outdoor gear to customers in a handful of
countries.

## Requirements
1. Application tables (these are *our* tables, not AppJars tables, so plain SQL is fine here):
   - `product_category` (id, name) — Tents, Backpacks, Footwear, Apparel, Camp Kitchen, Accessories.
   - `product` (id, name, category_id, unit_price) — about 30 products with realistic names and
     prices.
   - `customer` (id, name, email `@example.com`, country, city, created_at) — about 300 customers
     in 6 countries (United States, Canada, United Kingdom, Germany, Argentina, Australia).
   - `orders` (id, customer_id, order_date, status, total) — status `PAID`, `SHIPPED`, `REFUNDED`.
   - `order_item` (id, order_id, product_id, quantity, unit_price).
2. Create the schema with `src/main/resources/schema.sql` (H2 syntax, `CREATE TABLE IF NOT EXISTS`).
   Make sure Spring Boot runs it and that it does not clash with the Hibernate schema handling the
   AppJars rely on (`spring.jpa.hibernate.ddl-auto=update` must stay).
3. Generate the rows in Java at startup (an `ApplicationRunner`), only when `orders` is empty, using
   a **fixed random seed** so every run produces the same data:
   - About 2,500 orders covering the **last 12 months up to today**, 1–4 items each.
   - Believable shape: steady growth over the year, a peak in November–December, weekends a bit
     busier, Footwear and Tents bringing most revenue, about 3% refunded.
   - `orders.total` equals the sum of its items.
4. Seeding must never stop the application from starting: log a warning and continue.

## Out of scope
Inventory, shipping costs, discounts, currencies (everything is USD).

## Acceptance criteria
- On a fresh start the log reports how many customers, products and orders were created.
- `SELECT count(*) FROM orders` is around 2,500 and the most recent order is from the last few days.
