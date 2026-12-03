--liquibase formatted sql
--changeset marketplace:002
ALTER TABLE product ADD CONSTRAINT uq_product_category_name UNIQUE (category_code, name);
ALTER TABLE purchase_order ADD CONSTRAINT uq_order_reference UNIQUE (reference);
CREATE INDEX idx_product_name ON product(name);
CREATE INDEX idx_order_line_product ON order_line(product_id);
CREATE INDEX idx_order_placed_at ON purchase_order(placed_at);
--rollback DROP INDEX idx_order_placed_at, idx_order_line_product, idx_product_name;
--rollback ALTER TABLE purchase_order DROP CONSTRAINT uq_order_reference;
--rollback ALTER TABLE product DROP CONSTRAINT uq_product_category_name;
