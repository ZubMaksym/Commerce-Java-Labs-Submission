--liquibase formatted sql
--changeset marketplace:003
INSERT INTO category(code, label) VALUES
    ('TOYS', 'Toys'), ('FOOD', 'Food'), ('EQUIPMENT', 'Equipment');
--rollback DELETE FROM category WHERE code IN ('TOYS', 'FOOD', 'EQUIPMENT');

--changeset marketplace:004 context:@demo
INSERT INTO product(id, name, category_code, price, seller_email) VALUES
    ('00000000-0000-4000-8000-000000000001', 'Comet Yarn', 'TOYS', 8.50, 'shop@cosmo.example'),
    ('00000000-0000-4000-8000-000000000002', 'Galaxy Milk', 'FOOD', 3.25, 'shop@cosmo.example');
--rollback DELETE FROM product WHERE id IN ('00000000-0000-4000-8000-000000000001', '00000000-0000-4000-8000-000000000002');
