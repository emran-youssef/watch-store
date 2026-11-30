-- The movement MECHANICAL is now called AUTOMATIC
ALTER TABLE products
DROP CHECK ck_products_movement;

UPDATE products
SET movement = 'AUTOMATIC'
WHERE movement = 'MECHANICAL';

ALTER TABLE products
ADD CONSTRAINT ck_products_movement CHECK (movement IN ('AUTOMATIC', 'QUARTZ'));
