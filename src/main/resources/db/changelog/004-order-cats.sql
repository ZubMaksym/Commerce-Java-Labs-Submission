--liquibase formatted sql
--changeset marketplace:005
CREATE TABLE order_cat (
    order_id bigint NOT NULL REFERENCES purchase_order(id) ON DELETE CASCADE,
    position integer NOT NULL,
    cat_name varchar(60) NOT NULL CHECK (btrim(cat_name) <> ''),
    PRIMARY KEY (order_id, position)
);
--rollback DROP TABLE order_cat;
