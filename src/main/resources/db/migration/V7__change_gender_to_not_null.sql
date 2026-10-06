
-- gender row must be required!
ALTER TABLE products
MODIFY COLUMN gender VARCHAR(10) NOT NULL;