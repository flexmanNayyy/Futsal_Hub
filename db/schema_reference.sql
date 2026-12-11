-- Reference schema — matches what Hibernate ddl-auto=update generates from the entities.
-- You normally don't need to run this by hand; it's here for documentation / manual setup.

CREATE DATABASE IF NOT EXISTS futsal_hub;
USE futsal_hub;

CREATE TABLE teams (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(100) NOT NULL UNIQUE,
  email VARCHAR(150) NOT NULL UNIQUE,
  password VARCHAR(100) NOT NULL,
  contact_phone VARCHAR(30),
  is_admin BOOLEAN NOT NULL DEFAULT FALSE,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE fields (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(50) NOT NULL,
  location VARCHAR(150),
  price_per_hour DECIMAL(8,2)
);

CREATE TABLE bookings (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  field_id BIGINT NOT NULL,
  host_team_id BIGINT NOT NULL,
  opponent_team_id BIGINT NULL,
  start_time DATETIME NOT NULL,
  end_time DATETIME NOT NULL,
  type ENUM('PRIVATE','OPEN_CHALLENGE') NOT NULL,
  status ENUM('PENDING','CONFIRMED','CANCELLED') NOT NULL DEFAULT 'PENDING',
  version BIGINT DEFAULT 0,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (field_id) REFERENCES fields(id),
  FOREIGN KEY (host_team_id) REFERENCES teams(id),
  FOREIGN KEY (opponent_team_id) REFERENCES teams(id),
  UNIQUE KEY uq_field_slot (field_id, start_time, end_time)
);

CREATE TABLE challenge_requests (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  booking_id BIGINT NOT NULL,
  requesting_team_id BIGINT NOT NULL,
  status ENUM('PENDING','ACCEPTED','DECLINED') NOT NULL DEFAULT 'PENDING',
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (booking_id) REFERENCES bookings(id),
  FOREIGN KEY (requesting_team_id) REFERENCES teams(id),
  UNIQUE KEY uq_one_request_per_team (booking_id, requesting_team_id)
);

INSERT INTO fields (name, location, price_per_hour) VALUES
  ('Field A', 'Hub Main Building', 20.00),
  ('Field B', 'Hub Main Building', 20.00),
  ('Field C', 'Hub Annex', 18.00),
  ('Field D', 'Hub Annex', 18.00);

INSERT INTO teams (name, email, password, contact_phone, is_admin) VALUES
  ('Admin', 'admin@futsalhub.com', 'admin123', NULL, true);
