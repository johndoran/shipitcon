--liquibase formatted sql

--changeset shipitcon:008-run-up-plan-and-raffle-prices
-- The standard run-up plan, editable in the app instead of fixed in code: one row per step, how many days before the
-- event it's due, and who usually does it. Shared by every event. "Add the standard run-up" copies it into an event's
-- tasks; changing the plan doesn't change tasks already added.
-- And the raffle's prices per event (2026: 10 a line, 3 lines for 20).

CREATE TABLE run_up_step (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(300) NOT NULL,
    area VARCHAR(30) NOT NULL,
    days_before INT NOT NULL,
    owner_id BIGINT,
    CONSTRAINT fk_run_up_step_owner FOREIGN KEY (owner_id) REFERENCES organiser (id) ON DELETE SET NULL
) DEFAULT CHARSET=utf8mb4;

INSERT INTO run_up_step (title, area, days_before) VALUES
    ('Set the date and the budget', 'GENERAL', 300),
    ('Shortlist and book the main venue', 'VENUE', 270),
    ('Open the call for papers', 'SPEAKERS', 240),
    ('Send sponsorship packages to prospects', 'SPONSORS', 240),
    ('Invite keynote speakers', 'SPEAKERS', 210),
    ('Put tickets on sale', 'REGISTRATION', 180),
    ('Book AV, catering and the photographer', 'VENUE', 150),
    ('Pick this year''s charity and ask them to take part', 'CHARITY', 150),
    ('Close the call for papers', 'SPEAKERS', 120),
    ('Pick the talks and reply to every submitter', 'SPEAKERS', 100),
    ('Book speaker travel and hotels', 'SPEAKERS', 90),
    ('Ask sponsors and local businesses for raffle prizes', 'RAFFLE', 90),
    ('Publish the schedule', 'SCHEDULE', 90),
    ('Book the speaker dinner and after-party venues', 'VENUE', 75),
    ('Order swag: full range of T-shirt sizes, pens, big stickers, no year on it', 'SWAG', 60),
    ('Get each sponsor''s list of merch and leaflets', 'SPONSORS', 45),
    ('Send speakers arrival details: where to check in, when to come, a contact number', 'SPEAKERS', 30),
    ('Chase promised raffle prizes and get them in hand', 'RAFFLE', 21),
    ('Recruit volunteers, including one to look after speakers', 'REGISTRATION', 21),
    ('Print speaker thank-you cards', 'SPEAKERS', 21),
    ('Send badges to print, with plenty of blank cards', 'REGISTRATION', 14),
    ('Get every speaker dinner answer and dietary need, and confirm numbers with the restaurant', 'SPEAKERS', 10),
    ('Circulate who registered since badges went to print', 'REGISTRATION', 7),
    ('Give the photographer a shot list, including the group speaker shot', 'GENERAL', 7),
    ('Print raffle tickets and get a float and a bucket', 'RAFFLE', 7),
    ('Pack spare Mac display adapters', 'SCHEDULE', 3),
    ('Run sheet for the day', 'GENERAL', 0),
    ('Thank the speakers and settle supplier invoices', 'GENERAL', -3),
    ('Send the charity what we raised, and thank the raffle donors', 'CHARITY', -14);

CREATE TABLE raffle_price (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_id BIGINT NOT NULL,
    line_count INT NOT NULL,
    price DECIMAL(12, 2) NOT NULL,
    CONSTRAINT fk_raffle_price_event FOREIGN KEY (event_id) REFERENCES event (id) ON DELETE CASCADE
) DEFAULT CHARSET=utf8mb4;
