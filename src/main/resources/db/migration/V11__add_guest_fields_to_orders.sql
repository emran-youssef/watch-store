-- A guest can place an order without an account: no user, but a full name and an email
ALTER TABLE orders
    MODIFY user_id BIGINT NULL,
    ADD COLUMN guest_full_name VARCHAR(200) NULL,
    ADD COLUMN guest_email     VARCHAR(255) NULL,
    -- An order is either a customer's (a user, no guest details) or a guest's (no user, both guest details)
    ADD CONSTRAINT ck_orders_customer_or_guest CHECK (
        (user_id IS NOT NULL AND guest_full_name IS NULL AND guest_email IS NULL)
        OR (user_id IS NULL AND guest_full_name IS NOT NULL AND guest_email IS NOT NULL)
    );
