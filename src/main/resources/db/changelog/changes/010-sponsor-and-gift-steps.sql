--liquibase formatted sql

--changeset shipitcon:010-sponsor-and-gift-steps
-- Three steps the plan was missing: putting sponsors in as they sign, giving their benefits to someone, and speaker
-- gifts. Like 008's, they're a starting point to change on the Standard run-up plan page.

INSERT INTO run_up_step (title, area, days_before) VALUES
    ('Add each sponsor as they sign, with their level and any named sponsorship', 'SPONSORS', 180),
    ('Add each sponsor''s package and put someone on every benefit', 'SPONSORS', 80),
    ('Pick and order speaker gifts', 'SPEAKERS', 45);
