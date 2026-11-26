CREATE TABLE users (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(100) NOT NULL,
  email VARCHAR(190) NOT NULL UNIQUE,
  password_hash VARCHAR(100) NOT NULL,
  role VARCHAR(20) NOT NULL,
  created_at DATETIME(6) NOT NULL
) ENGINE=InnoDB;

CREATE TABLE events (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  organizer_id BIGINT NOT NULL,
  title VARCHAR(200) NOT NULL,
  description VARCHAR(4000),
  venue VARCHAR(200) NOT NULL,
  city VARCHAR(100) NOT NULL,
  category VARCHAR(50) NOT NULL,
  starts_at DATETIME(6) NOT NULL,
  ends_at DATETIME(6) NOT NULL,
  status VARCHAR(20) NOT NULL,
  created_at DATETIME(6) NOT NULL,
  CONSTRAINT fk_events_org FOREIGN KEY (organizer_id) REFERENCES users(id),
  INDEX idx_events_status_start (status, starts_at),
  INDEX idx_events_city (city),
  INDEX idx_events_org (organizer_id)
) ENGINE=InnoDB;

CREATE TABLE ticket_tiers (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  event_id BIGINT NOT NULL,
  name VARCHAR(100) NOT NULL,
  price_cents INT NOT NULL,
  currency CHAR(3) NOT NULL,
  capacity INT NOT NULL,
  sold INT NOT NULL DEFAULT 0,
  CONSTRAINT fk_tiers_event FOREIGN KEY (event_id) REFERENCES events(id),
  CONSTRAINT chk_tier_sold CHECK (sold >= 0 AND sold <= capacity),
  INDEX idx_tiers_event (event_id)
) ENGINE=InnoDB;

CREATE TABLE bookings (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  event_id BIGINT NOT NULL,
  tier_id BIGINT NOT NULL,
  quantity INT NOT NULL,
  total_cents INT NOT NULL,
  currency CHAR(3) NOT NULL,
  status VARCHAR(20) NOT NULL,
  payment_ref VARCHAR(100),
  idempotency_key VARCHAR(100) NOT NULL,
  created_at DATETIME(6) NOT NULL,
  CONSTRAINT fk_b_user FOREIGN KEY (user_id) REFERENCES users(id),
  CONSTRAINT fk_b_event FOREIGN KEY (event_id) REFERENCES events(id),
  CONSTRAINT fk_b_tier FOREIGN KEY (tier_id) REFERENCES ticket_tiers(id),
  UNIQUE KEY uq_b_idem (user_id, idempotency_key),
  INDEX idx_b_user (user_id),
  INDEX idx_b_event (event_id)
) ENGINE=InnoDB;

CREATE TABLE tickets (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  booking_id BIGINT NOT NULL,
  code VARCHAR(40) NOT NULL UNIQUE,
  checked_in_at DATETIME(6),
  CONSTRAINT fk_t_booking FOREIGN KEY (booking_id) REFERENCES bookings(id),
  INDEX idx_t_booking (booking_id)
) ENGINE=InnoDB;
