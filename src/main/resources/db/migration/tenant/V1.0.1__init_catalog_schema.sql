-- Catalog Schema Initialization
CREATE TABLE product_category (
    product_category_id UUID PRIMARY KEY,
    parent_category_id UUID REFERENCES product_category(product_category_id),
    category_name VARCHAR(255) NOT NULL,
    description TEXT,
    long_description TEXT,
    category_image_url VARCHAR(255),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE product (
    product_id UUID PRIMARY KEY,
    product_type VARCHAR(20) NOT NULL,
    internal_name VARCHAR(255),
    brand_name VARCHAR(100),
    product_name VARCHAR(255) NOT NULL,
    description TEXT,
    long_description TEXT,
    small_image_url VARCHAR(255),
    medium_image_url VARCHAR(255),
    large_image_url VARCHAR(255),
    is_variant BOOLEAN DEFAULT FALSE,
    virtual_variant_id UUID, -- Reference for variants
    attributes JSONB, -- Flexible attributes to avoid EAV complexity
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE product_category_member (
    product_id UUID NOT NULL REFERENCES product(product_id),
    product_category_id UUID NOT NULL REFERENCES product_category(product_category_id),
    from_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    thru_date TIMESTAMP,
    sequence_num INTEGER,
    PRIMARY KEY (product_id, product_category_id, from_date)
);

CREATE TABLE product_price (
    product_price_id UUID PRIMARY KEY,
    product_id UUID NOT NULL REFERENCES product(product_id),
    product_price_type_id VARCHAR(20) NOT NULL, -- DEFAULT, LIST, PROMO
    currency_uom_id VARCHAR(10) NOT NULL, -- USD, EUR
    price DECIMAL(18, 4) NOT NULL,
    from_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    thru_date TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_product_name ON product(product_name);
CREATE INDEX idx_product_attributes ON product USING GIN (attributes);
