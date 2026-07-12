CREATE TABLE sectors (
    code VARCHAR(20) NOT NULL,
    base_price DECIMAL(10, 2) NOT NULL,
    max_capacity INT NOT NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (code),
    CONSTRAINT chk_sectors_base_price_non_negative CHECK (base_price >= 0),
    CONSTRAINT chk_sectors_max_capacity_positive CHECK (max_capacity > 0)
);

CREATE TABLE parking_spots (
    id BIGINT NOT NULL,
    sector_code VARCHAR(20) NOT NULL,
    lat DECIMAL(9, 6) NOT NULL,
    lng DECIMAL(9, 6) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE',
    occupied_license_plate VARCHAR(20) NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT fk_parking_spots_sector FOREIGN KEY (sector_code) REFERENCES sectors (code),
    CONSTRAINT uq_parking_spots_coordinates UNIQUE (lat, lng),
    CONSTRAINT chk_parking_spots_status CHECK (status IN ('AVAILABLE', 'OCCUPIED'))
);

CREATE INDEX idx_parking_spots_sector_status ON parking_spots (sector_code, status);

CREATE TABLE parking_sessions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    license_plate VARCHAR(20) NOT NULL,
    sector_code VARCHAR(20) NULL,
    spot_id BIGINT NULL,
    entry_time TIMESTAMP(3) NOT NULL,
    parked_time TIMESTAMP(3) NULL,
    exit_time TIMESTAMP(3) NULL,
    price_per_hour DECIMAL(10, 2) NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT fk_parking_sessions_sector FOREIGN KEY (sector_code) REFERENCES sectors (code),
    CONSTRAINT fk_parking_sessions_spot FOREIGN KEY (spot_id) REFERENCES parking_spots (id),
    CONSTRAINT chk_parking_sessions_status CHECK (status IN ('OPEN', 'PARKED', 'CLOSED')),
    CONSTRAINT chk_parking_sessions_price_non_negative CHECK (price_per_hour IS NULL OR price_per_hour >= 0)
);

CREATE INDEX idx_parking_sessions_license_status ON parking_sessions (license_plate, status);
CREATE INDEX idx_parking_sessions_sector_entry ON parking_sessions (sector_code, entry_time);

CREATE TABLE revenue_records (
    id BIGINT NOT NULL AUTO_INCREMENT,
    parking_session_id BIGINT NOT NULL,
    sector_code VARCHAR(20) NOT NULL,
    license_plate VARCHAR(20) NOT NULL,
    revenue_date DATE NOT NULL,
    amount DECIMAL(10, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'BRL',
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT fk_revenue_records_session FOREIGN KEY (parking_session_id) REFERENCES parking_sessions (id),
    CONSTRAINT fk_revenue_records_sector FOREIGN KEY (sector_code) REFERENCES sectors (code),
    CONSTRAINT uq_revenue_records_session UNIQUE (parking_session_id),
    CONSTRAINT chk_revenue_records_amount_non_negative CHECK (amount >= 0)
);

CREATE INDEX idx_revenue_records_sector_date ON revenue_records (sector_code, revenue_date);
