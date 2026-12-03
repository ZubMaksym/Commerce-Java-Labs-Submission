--liquibase formatted sql
--changeset marketplace:001
CREATE TABLE category (
    code varchar(24) PRIMARY KEY,
    label varchar(100) NOT NULL CHECK (btrim(label) <> ''),
    CHECK (code IN ('TOYS', 'FOOD', 'EQUIPMENT'))
);

CREATE TABLE product (
    id uuid PRIMARY KEY,
    name varchar(100) NOT NULL CHECK (btrim(name) <> ''),
    category_code varchar(24) NOT NULL REFERENCES category(code),
    price numeric(12,2) NOT NULL CHECK (price > 0),
    seller_email varchar(254) NOT NULL
);

CREATE SEQUENCE purchase_order_seq INCREMENT BY 1;
CREATE TABLE purchase_order (
    id bigint PRIMARY KEY DEFAULT nextval('purchase_order_seq'),
    reference varchar(64) NOT NULL CHECK (btrim(reference) <> ''),
    placed_at timestamptz NOT NULL
);
ALTER SEQUENCE purchase_order_seq OWNED BY purchase_order.id;

CREATE TABLE order_line (
    order_id bigint NOT NULL REFERENCES purchase_order(id) ON DELETE CASCADE,
    position integer NOT NULL,
    product_id uuid NOT NULL REFERENCES product(id),
    unit_price numeric(12,2) NOT NULL CHECK (unit_price > 0),
    quantity integer NOT NULL CHECK (quantity > 0),
    PRIMARY KEY (order_id, position)
);
--rollback DROP TABLE order_line, purchase_order, product, category;
