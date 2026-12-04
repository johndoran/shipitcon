--liquibase formatted sql

--changeset shipitcon:001-schema
-- Every table but swag_item and lesson belongs to one edition of the conference (event).
-- Swag stock and lessons carry from year to year, so they belong to none.
-- Written once for MySQL and H2 (MySQL mode): keep to SQL both accept.

CREATE TABLE event (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    starts_on DATE NOT NULL,
    ends_on DATE,
    city VARCHAR(100),
    theme VARCHAR(300),
    capacity INT,
    ticket_price DECIMAL(12,2),
    speaker_target INT,
    notes VARCHAR(2000)
) DEFAULT CHARSET=utf8mb4;

CREATE TABLE task (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_id BIGINT NOT NULL,
    title VARCHAR(300) NOT NULL,
    area VARCHAR(30) NOT NULL,
    owner VARCHAR(100),
    due_on DATE,
    status VARCHAR(20) NOT NULL,
    notes VARCHAR(2000),
    CONSTRAINT fk_task_event FOREIGN KEY (event_id) REFERENCES event (id) ON DELETE CASCADE
) DEFAULT CHARSET=utf8mb4;

CREATE TABLE supplier (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_id BIGINT NOT NULL,
    name VARCHAR(200) NOT NULL,
    category VARCHAR(30) NOT NULL,
    status VARCHAR(20) NOT NULL,
    contact_name VARCHAR(200),
    contact_email VARCHAR(200),
    contact_phone VARCHAR(50),
    capacity INT,
    quote DECIMAL(12,2),
    notes VARCHAR(2000),
    CONSTRAINT fk_supplier_event FOREIGN KEY (event_id) REFERENCES event (id) ON DELETE CASCADE
) DEFAULT CHARSET=utf8mb4;

CREATE TABLE speaker (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_id BIGINT NOT NULL,
    name VARCHAR(200) NOT NULL,
    email VARCHAR(200),
    phone VARCHAR(50),
    company VARCHAR(200),
    talk_title VARCHAR(300),
    talk_abstract VARCHAR(4000),
    status VARCHAR(20) NOT NULL,
    travel_needed BIT(1) NOT NULL,
    travel_booked BIT(1) NOT NULL,
    hotel_booked BIT(1) NOT NULL,
    arrival VARCHAR(300),
    thank_you_sent BIT(1) NOT NULL,
    notes VARCHAR(2000),
    CONSTRAINT fk_speaker_event FOREIGN KEY (event_id) REFERENCES event (id) ON DELETE CASCADE
) DEFAULT CHARSET=utf8mb4;

CREATE TABLE schedule_slot (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_id BIGINT NOT NULL,
    slot_date DATE NOT NULL,
    starts_at TIME NOT NULL,
    ends_at TIME NOT NULL,
    title VARCHAR(300) NOT NULL,
    kind VARCHAR(20) NOT NULL,
    room VARCHAR(100),
    speaker_id BIGINT,
    CONSTRAINT fk_slot_event FOREIGN KEY (event_id) REFERENCES event (id) ON DELETE CASCADE,
    CONSTRAINT fk_slot_speaker FOREIGN KEY (speaker_id) REFERENCES speaker (id) ON DELETE SET NULL
) DEFAULT CHARSET=utf8mb4;

CREATE TABLE budget_line (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_id BIGINT NOT NULL,
    category VARCHAR(30) NOT NULL,
    description VARCHAR(300) NOT NULL,
    quoted DECIMAL(12,2),
    committed DECIMAL(12,2),
    paid DECIMAL(12,2),
    notes VARCHAR(2000),
    CONSTRAINT fk_budget_event FOREIGN KEY (event_id) REFERENCES event (id) ON DELETE CASCADE
) DEFAULT CHARSET=utf8mb4;

CREATE TABLE sponsor (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_id BIGINT NOT NULL,
    name VARCHAR(200) NOT NULL,
    tier VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL,
    amount DECIMAL(12,2),
    amount_paid DECIMAL(12,2),
    contact_name VARCHAR(200),
    contact_email VARCHAR(200),
    merch VARCHAR(1000),
    notes VARCHAR(2000),
    CONSTRAINT fk_sponsor_event FOREIGN KEY (event_id) REFERENCES event (id) ON DELETE CASCADE
) DEFAULT CHARSET=utf8mb4;

CREATE TABLE attendee (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_id BIGINT NOT NULL,
    name VARCHAR(200) NOT NULL,
    email VARCHAR(200),
    company VARCHAR(200),
    ticket_type VARCHAR(20) NOT NULL,
    tshirt_size VARCHAR(10),
    badge_printed BIT(1) NOT NULL,
    checked_in BIT(1) NOT NULL,
    notes VARCHAR(1000),
    CONSTRAINT fk_attendee_event FOREIGN KEY (event_id) REFERENCES event (id) ON DELETE CASCADE
) DEFAULT CHARSET=utf8mb4;

CREATE TABLE swag_item (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    in_stock INT NOT NULL,
    reorder_below INT,
    notes VARCHAR(1000)
) DEFAULT CHARSET=utf8mb4;

CREATE TABLE lesson (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    area VARCHAR(30) NOT NULL,
    lesson VARCHAR(1000) NOT NULL,
    learned_in VARCHAR(20),
    status VARCHAR(20) NOT NULL
) DEFAULT CHARSET=utf8mb4;

CREATE INDEX idx_task_event_due ON task (event_id, due_on);
CREATE INDEX idx_slot_event_day ON schedule_slot (event_id, slot_date, starts_at);
