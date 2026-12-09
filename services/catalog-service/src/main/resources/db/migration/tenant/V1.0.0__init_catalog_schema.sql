-- Catalog Schema - Product and Category Management
CREATE TABLE IF NOT EXISTS product (
    product_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(255) NOT NULL,
    description TEXT,
    sku VARCHAR(100) UNIQUE NOT NULL,
    price DECIMAL(12, 2) NOT NULL,
    cost_price DECIMAL(12, 2),
    stock_quantity INTEGER NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    attributes JSONB,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_product_sku ON product(sku);
CREATE INDEX idx_product_status ON product(status);
CREATE INDEX idx_product_created_at ON product(created_at DESC);

CREATE TABLE IF NOT EXISTS product_category (
    category_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(255) NOT NULL,
    description TEXT,
    parent_category_id UUID,
    sort_order INTEGER DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_parent_category FOREIGN KEY (parent_category_id)
        REFERENCES product_category(category_id) ON DELETE SET NULL
);

CREATE INDEX idx_product_category_parent ON product_category(parent_category_id);
CREATE INDEX idx_product_category_sort ON product_category(sort_order);

CREATE TABLE IF NOT EXISTS product_category_member (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id UUID NOT NULL,
    category_id UUID NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_product_member FOREIGN KEY (product_id)
        REFERENCES product(product_id) ON DELETE CASCADE,
    CONSTRAINT fk_category_member FOREIGN KEY (category_id)
        REFERENCES product_category(category_id) ON DELETE CASCADE,
    CONSTRAINT unique_product_category UNIQUE (product_id, category_id)
);

CREATE INDEX idx_category_member_product ON product_category_member(product_id);
CREATE INDEX idx_category_member_category ON product_category_member(category_id);

CREATE TABLE IF NOT EXISTS product_price (
    price_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id UUID NOT NULL,
    price DECIMAL(12, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    effective_date TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    expiry_date TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_product_price FOREIGN KEY (product_id)
        REFERENCES product(product_id) ON DELETE CASCADE
);

CREATE INDEX idx_product_price_product ON product_price(product_id);
CREATE INDEX idx_product_price_effective ON product_price(effective_date DESC);

-- Row Level Security
ALTER TABLE product ENABLE ROW LEVEL SECURITY;
CREATE POLICY product_select_policy ON product
    FOR SELECT USING (true);

CREATE POLICY product_insert_policy ON product
    FOR INSERT WITH CHECK (true);

CREATE POLICY product_update_policy ON product
    FOR UPDATE USING (true);

CREATE POLICY product_delete_policy ON product
    FOR DELETE USING (true);

ALTER TABLE product_category ENABLE ROW LEVEL SECURITY;
CREATE POLICY product_category_select_policy ON product_category
    FOR SELECT USING (true);

ALTER TABLE product_category_member ENABLE ROW LEVEL SECURITY;
CREATE POLICY product_category_member_select_policy ON product_category_member
    FOR SELECT USING (true);

ALTER TABLE product_price ENABLE ROW LEVEL SECURITY;
CREATE POLICY product_price_select_policy ON product_price
    FOR SELECT USING (true);

ALTER TABLE product_price ENABLE ROW LEVEL SECURITY;
CREATE POLICY product_price_insert_policy ON product_price
    FOR INSERT WITH CHECK (true);

ALTER TABLE product_price ENABLE ROW LEVEL SECURITY;
CREATE POLICY product_price_update_policy ON product_price
    FOR UPDATE USING (true);

ALTER TABLE product_price ENABLE ROW LEVEL SECURITY;
CREATE POLICY product_price_delete_policy ON product_price
    FOR DELETE USING (true);
