

ALTER TABLE products
ADD COLUMN  gender VARCHAR(10),
ADD CONSTRAINT ck_products_gender CHECK (gender IN ('MALE', 'FEMALE'));