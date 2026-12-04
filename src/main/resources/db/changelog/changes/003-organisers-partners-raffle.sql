--liquibase formatted sql

--changeset shipitcon:003-organisers-partners-raffle
-- Sign-in moves from Google to a username and password per organiser, stored here (bcrypt hashes only).
-- Partners (charities, communities, media) and raffle prizes belong to one event, like everything else.

CREATE TABLE organiser (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL,
    display_name VARCHAR(100) NOT NULL,
    password_hash VARCHAR(200) NOT NULL,
    CONSTRAINT uq_organiser_username UNIQUE (username)
) DEFAULT CHARSET=utf8mb4;

CREATE TABLE partner (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_id BIGINT NOT NULL,
    name VARCHAR(200) NOT NULL,
    kind VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL,
    involvement VARCHAR(300),
    owner VARCHAR(100),
    follow_up_on DATE,
    contact_name VARCHAR(200),
    contact_email VARCHAR(200),
    contact_phone VARCHAR(50),
    raised DECIMAL(12,2),
    notes VARCHAR(2000),
    CONSTRAINT fk_partner_event FOREIGN KEY (event_id) REFERENCES event (id) ON DELETE CASCADE
) DEFAULT CHARSET=utf8mb4;

CREATE INDEX ix_partner_event ON partner (event_id);

CREATE TABLE raffle_prize (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_id BIGINT NOT NULL,
    prize VARCHAR(200) NOT NULL,
    donor VARCHAR(200),
    status VARCHAR(20) NOT NULL,
    prize_value DECIMAL(12,2),
    owner VARCHAR(100),
    follow_up_on DATE,
    winner VARCHAR(200),
    notes VARCHAR(2000),
    CONSTRAINT fk_raffle_prize_event FOREIGN KEY (event_id) REFERENCES event (id) ON DELETE CASCADE
) DEFAULT CHARSET=utf8mb4;

CREATE INDEX ix_raffle_prize_event ON raffle_prize (event_id);
