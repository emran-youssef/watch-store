-- Text the owner may write about the watch; NULL when there is none
ALTER TABLE products
ADD COLUMN details VARCHAR(1000);
