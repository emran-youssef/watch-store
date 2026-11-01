-- Optimistic lock: two requests changing one order at once, only the first save wins
ALTER TABLE orders
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
