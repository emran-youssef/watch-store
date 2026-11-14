CREATE TABLE idempotency_keys (
id BIGINT AUTO_INCREMENT NOT NULL,
idempotency_key BINARY(16) NOT NULL,
order_id  BINARY(16) NOT NULL,
created_at DATETIME(6) NOT NULL,

CONSTRAINT pk_idempotency_keys PRIMARY KEY (id),
CONSTRAINT uk_idempotency_keys_order_id UNIQUE(order_id),
CONSTRAINT uk_idempotency_keys_key UNIQUE(idempotency_key),
CONSTRAINT fk_idempotency_keys_order FOREIGN KEY (order_id) REFERENCES orders(id)
)
