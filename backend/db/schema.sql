-- Reference schema (MySQL 8). The backend creates/updates these tables itself
-- (spring.jpa.hibernate.ddl-auto=update), so running this file is optional.
-- Use it if you prefer to manage the schema by hand: set ddl-auto=validate afterwards.

CREATE DATABASE IF NOT EXISTS aone CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE aone;

CREATE TABLE IF NOT EXISTS users (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  name          VARCHAR(255),
  phone         VARCHAR(255) NOT NULL UNIQUE,
  password_hash VARCHAR(255),
  token         VARCHAR(255) UNIQUE
);

CREATE TABLE IF NOT EXISTS vendors (
  id        BIGINT AUTO_INCREMENT PRIMARY KEY,
  name      VARCHAR(255),
  type      VARCHAR(32),          -- FOOD | GROCERY | SHOP
  address   VARCHAR(255),
  rating    DOUBLE NOT NULL DEFAULT 0,
  open_now  BIT NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS products (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  vendor_id  BIGINT,
  name       VARCHAR(255),
  price      DECIMAL(10,2),
  available  BIT NOT NULL DEFAULT 1,
  INDEX idx_products_vendor (vendor_id)
);

CREATE TABLE IF NOT EXISTS orders (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id      BIGINT,
  vendor_id    BIGINT,
  address      VARCHAR(255),
  subtotal     DECIMAL(10,2),
  delivery_fee DECIMAL(10,2),
  total        DECIMAL(10,2),
  status       VARCHAR(32),       -- PLACED | CONFIRMED | PREPARING | OUT_FOR_DELIVERY | DELIVERED | CANCELLED
  created_at   DATETIME(6),
  INDEX idx_orders_user (user_id)
);

CREATE TABLE IF NOT EXISTS order_items (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  order_id    BIGINT,
  product_id  BIGINT,
  name        VARCHAR(255),
  price       DECIMAL(10,2),
  qty         INT NOT NULL,
  INDEX idx_items_order (order_id)
);

CREATE TABLE IF NOT EXISTS rides (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id     BIGINT,
  pickup      VARCHAR(255),
  dropoff     VARCHAR(255),
  distance_km DOUBLE NOT NULL,
  vehicle     VARCHAR(16),        -- BIKE | AUTO | CAR
  fare        DECIMAL(10,2),
  status      VARCHAR(32),        -- REQUESTED | DRIVER_ASSIGNED | ARRIVING | IN_PROGRESS | COMPLETED | CANCELLED
  created_at  DATETIME(6),
  INDEX idx_rides_user (user_id)
);

CREATE TABLE IF NOT EXISTS trips (
  id              BIGINT AUTO_INCREMENT PRIMARY KEY,
  origin          VARCHAR(255),
  destination     VARCHAR(255),
  depart_at       DATETIME(6),
  operator        VARCHAR(255),
  seats_available INT NOT NULL,
  price_per_seat  DECIMAL(10,2),
  INDEX idx_trips_route (origin, destination, depart_at)
);

CREATE TABLE IF NOT EXISTS trip_bookings (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id     BIGINT,
  trip_id     BIGINT,
  seats       INT NOT NULL,
  total       DECIMAL(10,2),
  status      VARCHAR(32),
  created_at  DATETIME(6),
  INDEX idx_bookings_user (user_id)
);
