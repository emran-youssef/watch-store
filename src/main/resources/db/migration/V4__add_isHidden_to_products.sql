
-- add a isHidden column to products table SOFT-DELETE

ALTER TABLE products
    ADD COLUMN isHidden BOOLEAN NOT NULL DEFAULT FALSE;