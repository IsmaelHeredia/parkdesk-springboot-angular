CREATE TABLE business_profile (
    id             INTEGER      PRIMARY KEY,
    name           VARCHAR(60)  NOT NULL,
    address        VARCHAR(120) NOT NULL,
    tax_id         VARCHAR(13)  NOT NULL,
    phone          VARCHAR(30)  NOT NULL,
    footer_note    VARCHAR(200) NOT NULL,
    point_of_sale  INTEGER      NOT NULL,
    updated_at     TIMESTAMPTZ  NOT NULL,
    CONSTRAINT ck_business_profile_single_row CHECK (id = 1),
    CONSTRAINT ck_business_profile_pos        CHECK (point_of_sale BETWEEN 1 AND 9999),
    CONSTRAINT ck_business_profile_name       CHECK (length(trim(name)) > 0)
);
