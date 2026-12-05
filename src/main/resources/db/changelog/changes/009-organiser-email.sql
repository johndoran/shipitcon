--liquibase formatted sql

--changeset shipitcon:009-organiser-email
-- An email address per organiser, for reminders and for hearing when someone gives you something. Optional: someone
-- without one still gets everything in their inbox.

ALTER TABLE organiser ADD COLUMN email VARCHAR(254);
