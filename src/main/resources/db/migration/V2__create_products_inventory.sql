CREATE TABLE products (
    id        BIGINT         NOT NULL AUTO_INCREMENT,
    name      VARCHAR(255)   NOT NULL,
    brand     VARCHAR(100)   NOT NULL,
    price     DECIMAL(10, 2) NOT NULL,
    -- MECHANICAL or QUARTZ
    movement  VARCHAR(20)    NOT NULL,
    color     VARCHAR(50)    NOT NULL,
    -- Case diameter in mm
    case_size DECIMAL(4, 1)  NOT NULL,
    CONSTRAINT pk_products PRIMARY KEY (id),
    CONSTRAINT ck_products_movement CHECK (movement IN ('MECHANICAL', 'QUARTZ')),
    CONSTRAINT ck_products_price CHECK (price >= 0),
    CONSTRAINT ck_products_case_size CHECK (case_size > 0)
);

-- Shared primary key: product_id is both the PK and the FK to products
CREATE TABLE inventory (
    product_id BIGINT NOT NULL,
    quantity   INT    NOT NULL,
    CONSTRAINT pk_inventory PRIMARY KEY (product_id),
    CONSTRAINT fk_inventory_product FOREIGN KEY (product_id) REFERENCES products (id),
    CONSTRAINT ck_inventory_quantity CHECK (quantity >= 0)
);
