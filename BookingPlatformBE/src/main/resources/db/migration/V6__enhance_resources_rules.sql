ALTER TABLE resources
    ADD COLUMN currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    ADD COLUMN min_booking_minutes INT NOT NULL DEFAULT 30,
    ADD COLUMN max_booking_minutes INT;

ALTER TABLE resources
    ADD CONSTRAINT chk_resources_currency CHECK (currency ~ '^[A-Z]{3}$'),
    ADD CONSTRAINT chk_resources_min_booking_minutes CHECK (min_booking_minutes > 0),
    ADD CONSTRAINT chk_resources_max_booking_minutes CHECK (
        max_booking_minutes IS NULL OR max_booking_minutes >= min_booking_minutes
    );

INSERT INTO resource_categories (name, description) VALUES
    ('EQUIPMENT', 'Shared hardware and equipment available for reservation')
ON CONFLICT (name) DO NOTHING;
