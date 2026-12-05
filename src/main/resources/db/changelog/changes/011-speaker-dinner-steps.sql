--liquibase formatted sql

--changeset shipitcon:011-speaker-dinner-steps
-- The speaker dinner gets its own steps: booking it apart from the after party, and inviting the speakers. The update
-- matches the step's 008 title, so a step already renamed in the app is left as it is.

UPDATE run_up_step SET title = 'Book the speaker dinner' WHERE title = 'Book the speaker dinner and after-party venues';

INSERT INTO run_up_step (title, area, days_before) VALUES
    ('Book the after-party venue', 'VENUE', 75),
    ('Invite the speakers to the dinner', 'SPEAKERS', 30);
