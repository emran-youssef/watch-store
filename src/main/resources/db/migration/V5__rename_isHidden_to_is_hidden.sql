-- Snake case, like every other column: the app's naming strategy looks for is_hidden
ALTER TABLE products
    RENAME COLUMN isHidden TO is_hidden;
