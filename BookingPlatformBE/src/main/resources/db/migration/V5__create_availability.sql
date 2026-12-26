CREATE TABLE resource_operating_hours (
                                          id UUID PRIMARY KEY,
                                          resource_id UUID NOT NULL REFERENCES resources(id) ON DELETE CASCADE,
                                          day_of_week VARCHAR(16) NOT NULL,
                                          open_time TIME NOT NULL,
                                          close_time TIME NOT NULL,
                                          is_closed BOOLEAN NOT NULL DEFAULT FALSE,
                                          created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                          updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                          CONSTRAINT uq_resource_day UNIQUE (resource_id, day_of_week),
                                          CONSTRAINT chk_operating_day CHECK (
                                              day_of_week IN ('MONDAY','TUESDAY','WEDNESDAY','THURSDAY','FRIDAY','SATURDAY','SUNDAY')
                                              )
);

CREATE TABLE resource_blocked_periods (
                                          id UUID PRIMARY KEY,
                                          resource_id UUID NOT NULL REFERENCES resources(id) ON DELETE CASCADE,
                                          start_time TIMESTAMPTZ NOT NULL,
                                          end_time TIMESTAMPTZ NOT NULL,
                                          reason VARCHAR(255) NOT NULL,
                                          created_by UUID REFERENCES users(id) ON DELETE SET NULL,
                                          created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                          CONSTRAINT chk_blocked_range CHECK (end_time > start_time)
);

CREATE TABLE resource_maintenance (
                                      id UUID PRIMARY KEY,
                                      resource_id UUID NOT NULL REFERENCES resources(id) ON DELETE CASCADE,
                                      start_time TIMESTAMPTZ NOT NULL,
                                      end_time TIMESTAMPTZ NOT NULL,
                                      description TEXT,
                                      status VARCHAR(32) NOT NULL DEFAULT 'SCHEDULED',
                                      created_by UUID REFERENCES users(id) ON DELETE SET NULL,
                                      created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                      updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                      CONSTRAINT chk_maintenance_range CHECK (end_time > start_time),
                                      CONSTRAINT chk_maintenance_status CHECK (status IN ('SCHEDULED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED'))
);

CREATE INDEX idx_blocked_resource_range ON resource_blocked_periods(resource_id, start_time, end_time);
CREATE INDEX idx_maintenance_resource_status_range ON resource_maintenance(resource_id, status, start_time, end_time);