-- Only the URL is stored; the file itself lives in object storage (R-14).
-- The oldest image (lowest id) is the product's thumbnail; images are shown in id order (OQ-12).
CREATE TABLE product_images (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    product_id BIGINT       NOT NULL,
    image_url  VARCHAR(512) NOT NULL,
    CONSTRAINT pk_product_images PRIMARY KEY (id),
    CONSTRAINT fk_product_images_product FOREIGN KEY (product_id) REFERENCES products (id)
);
