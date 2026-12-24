CREATE TABLE resource_categories (
                                     id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                     name VARCHAR(100) NOT NULL UNIQUE,
                                     description TEXT,
                                     created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                     updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE facilities (
                            id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                            name VARCHAR(100) NOT NULL UNIQUE,
                            description TEXT,
                            created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                            updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE resources (
                           id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                           location_id UUID NOT NULL REFERENCES locations(id) ON DELETE RESTRICT,
                           category_id UUID NOT NULL REFERENCES resource_categories(id) ON DELETE RESTRICT,
                           name VARCHAR(150) NOT NULL,
                           description TEXT,
                           capacity INT NOT NULL CHECK (capacity > 0),
                           price_per_hour DECIMAL(12, 2) NOT NULL CHECK (price_per_hour >= 0),
                           status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
                           approval_required BOOLEAN NOT NULL DEFAULT FALSE,
                           created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                           updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                           CONSTRAINT chk_resources_status CHECK (status IN ('ACTIVE', 'INACTIVE', 'MAINTENANCE'))
);

CREATE TABLE resource_facilities (
                                     resource_id UUID NOT NULL REFERENCES resources(id) ON DELETE CASCADE,
                                     facility_id UUID NOT NULL REFERENCES facilities(id) ON DELETE RESTRICT,
                                     PRIMARY KEY (resource_id, facility_id)
);

CREATE TABLE resource_images (
                                 id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                 resource_id UUID NOT NULL REFERENCES resources(id) ON DELETE CASCADE,
                                 image_url VARCHAR(500) NOT NULL,
                                 display_order INT NOT NULL DEFAULT 0,
                                 created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_resources_location_status ON resources(location_id, status);
CREATE INDEX idx_resources_category_status ON resources(category_id, status);
CREATE INDEX idx_resource_images_resource_order ON resource_images(resource_id, display_order);

INSERT INTO resource_categories (name, description) VALUES
                                                        ('MEETING_ROOM', 'Enclosed rooms for team meetings and client calls'),
                                                        ('PRIVATE_OFFICE', 'Dedicated lockable offices for teams'),
                                                        ('WORKING_DESK', 'Individual hot desks and dedicated seats'),
                                                        ('CONFERENCE_ROOM', 'Large rooms for workshops, town halls, and events')
    ON CONFLICT (name) DO NOTHING;