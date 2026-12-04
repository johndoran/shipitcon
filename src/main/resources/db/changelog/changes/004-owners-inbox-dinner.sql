--liquibase formatted sql

--changeset shipitcon:004-owners-inbox-dinner
-- "Who's on it" becomes a person on the Team (owner_id) instead of free text, on tasks, partners and raffle prizes,
-- and is added to suppliers, sponsors and speakers. Free-text owners matching someone's name or username carry over;
-- the rest are dropped (nothing was live when this ran). Removing someone from the Team leaves their things unowned.
-- The inbox: one row per thing someone was given or tagged in. And the speaker dinner with its guest list.

ALTER TABLE task ADD COLUMN owner_id BIGINT;
ALTER TABLE partner ADD COLUMN owner_id BIGINT;
ALTER TABLE raffle_prize ADD COLUMN owner_id BIGINT;
ALTER TABLE supplier ADD COLUMN owner_id BIGINT;
ALTER TABLE sponsor ADD COLUMN owner_id BIGINT;
ALTER TABLE speaker ADD COLUMN owner_id BIGINT;

UPDATE task SET owner_id = (SELECT MIN(o.id) FROM organiser o
    WHERE LOWER(o.display_name) = LOWER(TRIM(task.owner)) OR o.username = LOWER(TRIM(task.owner))) WHERE owner IS NOT NULL;
UPDATE partner SET owner_id = (SELECT MIN(o.id) FROM organiser o
    WHERE LOWER(o.display_name) = LOWER(TRIM(partner.owner)) OR o.username = LOWER(TRIM(partner.owner))) WHERE owner IS NOT NULL;
UPDATE raffle_prize SET owner_id = (SELECT MIN(o.id) FROM organiser o
    WHERE LOWER(o.display_name) = LOWER(TRIM(raffle_prize.owner)) OR o.username = LOWER(TRIM(raffle_prize.owner))) WHERE owner IS NOT NULL;

ALTER TABLE task DROP COLUMN owner;
ALTER TABLE partner DROP COLUMN owner;
ALTER TABLE raffle_prize DROP COLUMN owner;

ALTER TABLE task ADD CONSTRAINT fk_task_owner FOREIGN KEY (owner_id) REFERENCES organiser (id) ON DELETE SET NULL;
ALTER TABLE partner ADD CONSTRAINT fk_partner_owner FOREIGN KEY (owner_id) REFERENCES organiser (id) ON DELETE SET NULL;
ALTER TABLE raffle_prize ADD CONSTRAINT fk_raffle_prize_owner FOREIGN KEY (owner_id) REFERENCES organiser (id) ON DELETE SET NULL;
ALTER TABLE supplier ADD CONSTRAINT fk_supplier_owner FOREIGN KEY (owner_id) REFERENCES organiser (id) ON DELETE SET NULL;
ALTER TABLE sponsor ADD CONSTRAINT fk_sponsor_owner FOREIGN KEY (owner_id) REFERENCES organiser (id) ON DELETE SET NULL;
ALTER TABLE speaker ADD CONSTRAINT fk_speaker_owner FOREIGN KEY (owner_id) REFERENCES organiser (id) ON DELETE SET NULL;

CREATE TABLE notification (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    recipient_id BIGINT NOT NULL,
    event_id BIGINT,
    by_name VARCHAR(100),
    message VARCHAR(500) NOT NULL,
    link VARCHAR(300),
    created_at TIMESTAMP NOT NULL,
    read_at TIMESTAMP NULL,
    CONSTRAINT fk_notification_recipient FOREIGN KEY (recipient_id) REFERENCES organiser (id) ON DELETE CASCADE,
    CONSTRAINT fk_notification_event FOREIGN KEY (event_id) REFERENCES event (id) ON DELETE CASCADE
) DEFAULT CHARSET=utf8mb4;

CREATE INDEX ix_notification_recipient ON notification (recipient_id, read_at);

CREATE TABLE speaker_dinner (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_id BIGINT NOT NULL,
    venue VARCHAR(200),
    dinner_on DATE,
    starts_at TIME,
    table_for INT,
    status VARCHAR(20) NOT NULL,
    owner_id BIGINT,
    notes VARCHAR(2000),
    CONSTRAINT uq_speaker_dinner_event UNIQUE (event_id),
    CONSTRAINT fk_speaker_dinner_event FOREIGN KEY (event_id) REFERENCES event (id) ON DELETE CASCADE,
    CONSTRAINT fk_speaker_dinner_owner FOREIGN KEY (owner_id) REFERENCES organiser (id) ON DELETE SET NULL
) DEFAULT CHARSET=utf8mb4;

CREATE TABLE dinner_guest (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_id BIGINT NOT NULL,
    name VARCHAR(200) NOT NULL,
    role VARCHAR(20) NOT NULL,
    rsvp VARCHAR(20) NOT NULL,
    speaker_id BIGINT,
    dietary VARCHAR(200),
    notes VARCHAR(2000),
    CONSTRAINT fk_dinner_guest_event FOREIGN KEY (event_id) REFERENCES event (id) ON DELETE CASCADE,
    CONSTRAINT fk_dinner_guest_speaker FOREIGN KEY (speaker_id) REFERENCES speaker (id) ON DELETE SET NULL
) DEFAULT CHARSET=utf8mb4;

CREATE INDEX ix_dinner_guest_event ON dinner_guest (event_id);
