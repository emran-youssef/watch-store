-- unit_price and product_name_snapshot are copies taken when the order is placed
CREATE TABLE order_items (
    id                    BIGINT         NOT NULL AUTO_INCREMENT,
    order_id              BINARY(16)     NOT NULL,
    product_id            BIGINT         NOT NULL,
    quantity              INT            NOT NULL,
    unit_price            DECIMAL(10, 2) NOT NULL,
    product_name_snapshot VARCHAR(255)   NOT NULL,
    CONSTRAINT pk_order_items PRIMARY KEY (id),
    CONSTRAINT ck_order_items_quantity CHECK (quantity >= 1),
    -- A product appears only once in an order; a repeat means a bug, so the order fails
    CONSTRAINT uq_order_items_order_product UNIQUE (order_id, product_id),
    CONSTRAINT fk_order_items_order FOREIGN KEY (order_id) REFERENCES orders (id),
    CONSTRAINT fk_order_items_product FOREIGN KEY (product_id) REFERENCES products (id)
);
