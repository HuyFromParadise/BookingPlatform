CREATE TABLE locations (
                           id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                           name VARCHAR(150) NOT NULL,
                           description TEXT,
                           address VARCHAR(255) NOT NULL,
                           city VARCHAR(100) NOT NULL,
                           country VARCHAR(100) NOT NULL,
                           latitude DECIMAL(9, 6),
                           longitude DECIMAL(9, 6),
                           timezone VARCHAR(64) NOT NULL,
                           status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
                           created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                           updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                           CONSTRAINT chk_locations_status CHECK (status IN ('ACTIVE', 'INACTIVE', 'CLOSED'))
);

CREATE INDEX idx_locations_city_status ON locations(city, status);