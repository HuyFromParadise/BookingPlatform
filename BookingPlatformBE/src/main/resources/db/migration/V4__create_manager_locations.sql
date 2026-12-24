CREATE TABLE manager_locations (
                                   user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                                   location_id UUID NOT NULL REFERENCES locations(id) ON DELETE RESTRICT,
                                   assigned_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                   PRIMARY KEY (user_id, location_id)
);

CREATE INDEX idx_manager_locations_location_id ON manager_locations(location_id);