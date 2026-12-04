--liquibase formatted sql

--changeset shipitcon:006-real-sponsor-levels
-- The levels ShipItCon actually sells (Platinum, Gold, Community Partners, as on the 2026 rolling slides) replace the
-- made-up Headline/Silver/Bronze. Headline becomes Platinum; Silver and Bronze become Gold. A sponsor can also have one
-- named sponsorship on top (after party, Lunch and Learn, the Community Champion Awards, hospitality, financial assistance).

UPDATE sponsor SET tier = 'PLATINUM' WHERE tier = 'HEADLINE';
UPDATE sponsor SET tier = 'GOLD' WHERE tier IN ('SILVER', 'BRONZE');
ALTER TABLE sponsor ADD COLUMN named_sponsorship VARCHAR(30);
