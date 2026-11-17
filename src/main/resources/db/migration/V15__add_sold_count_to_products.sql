-- How many watches of this product were sold; goes up when an order is confirmed, never goes down
ALTER TABLE products
ADD COLUMN sold_count INT NOT NULL DEFAULT 0;

-- Fills it from old orders that were confirmed at some point; the owner cancels only confirmed orders
UPDATE products p
JOIN (
    SELECT oi.product_id, SUM(oi.quantity) AS sold
    FROM order_items oi
    JOIN orders o ON o.id = oi.order_id
    WHERE o.status IN ('CONFIRMED', 'OUT_FOR_DELIVERY', 'DELIVERED')
       OR (o.status = 'CANCELLED' AND o.cancelled_by = 'OWNER')
    GROUP BY oi.product_id
) s ON s.product_id = p.id
SET p.sold_count = s.sold;
