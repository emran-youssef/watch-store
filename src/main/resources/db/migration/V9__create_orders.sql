-- The delivery address and phone are copies taken when the order is placed
CREATE TABLE orders (
    id                       BINARY(16)     NOT NULL,
    user_id                  BIGINT         NOT NULL,
    status                   VARCHAR(20)    NOT NULL,
    payment_method           VARCHAR(20)    NOT NULL,
    total                    DECIMAL(12, 2) NOT NULL,
    delivery_city            VARCHAR(100)   NOT NULL,
    delivery_street          VARCHAR(255)   NOT NULL,
    delivery_building_number VARCHAR(20)    NULL,
    delivery_notes           VARCHAR(500)   NULL,
    phone                    VARCHAR(20)    NOT NULL,
    cancelled_by             VARCHAR(20)    NULL,
    created_at               DATETIME(6)    NOT NULL,
    CONSTRAINT pk_orders PRIMARY KEY (id),
    CONSTRAINT ck_orders_status CHECK (status IN ('PENDING', 'CONFIRMED', 'OUT_FOR_DELIVERY', 'DELIVERED', 'CANCELLED')),
    CONSTRAINT ck_orders_cancelled_by CHECK (cancelled_by IN ('CUSTOMER', 'OWNER')),
    CONSTRAINT fk_orders_user FOREIGN KEY (user_id) REFERENCES users (id),
    INDEX idx_orders_user (user_id),
    INDEX idx_orders_status (status)
);
