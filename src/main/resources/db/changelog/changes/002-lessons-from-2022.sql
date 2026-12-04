--liquibase formatted sql

--changeset shipitcon:002-lessons-from-2022
-- CB's notes from ShipItCon 2022, kept on the "ShipItCon: 2023" page in Notion, plus the 2022 merch stock take.

INSERT INTO lesson (area, lesson, learned_in, status) VALUES
('SPEAKERS', 'Give speakers a dedicated volunteer as point of contact on arrival: bring them to the green room and check in with tech.', '2022', 'OPEN'),
('SPEAKERS', 'Keep speaker accreditation cards separate, with their own section at registration.', '2022', 'OPEN'),
('SPEAKERS', 'Print speaker thank-you cards in advance (e.g. Moonpig, ShipItCon logo on the front).', '2022', 'OPEN'),
('SPEAKERS', 'Tell speakers in advance where to check in, and ask when they will arrive (whole day, or an hour before their talk).', '2022', 'OPEN'),
('SPEAKERS', 'Put every speaker''s phone number on the contact list ahead of time.', '2022', 'OPEN'),
('SPONSORS', 'Get a list of the merch each sponsor is bringing, in advance.', '2022', 'OPEN'),
('SPONSORS', 'Leaflets: junior dev and grad programme.', '2022', 'OPEN'),
('SWAG', 'Pens! From sponsors or with the swag.', '2022', 'OPEN'),
('SWAG', 'T-shirts: a better range of sizes. Blanch T-shirt Company were good quality with a good range of sizes.', '2022', 'OPEN'),
('SWAG', 'Bigger stickers.', '2022', 'OPEN'),
('SWAG', 'Don''t put the year on swag, so it can be reused.', '2022', 'OPEN'),
('SWAG', 'Idea: a laser-cut wooden rocket logo, maybe as a keyring.', '2022', 'OPEN'),
('REGISTRATION', 'Once badges go to print, circulate the list of people who registered since, so blank cards can be written before the day.', '2022', 'OPEN'),
('REGISTRATION', 'Reserved sign for the registration table with the ShipItCon and company logos.', '2022', 'OPEN'),
('REGISTRATION', 'An extra trestle table at the door to hide merch.', '2022', 'OPEN'),
('REGISTRATION', 'Print more blank badge cards: we nearly ran out in 2022.', '2022', 'OPEN'),
('VENUE', 'Speaker dinner: Isabelle''s was very late serving in 2022. Could we do a deal with Fire Restaurant?', '2022', 'OPEN'),
('VENUE', 'After party: the event finished at 4:30 and we were early for the venue. Stagger arrivals with photos on the way out.', '2022', 'OPEN'),
('VENUE', 'After party: Market Bar charged 12.5% on all drinks orders. Find an alternative venue.', '2022', 'OPEN'),
('SCHEDULE', 'Have spare Mac display adapters at the venue.', '2022', 'OPEN'),
('GENERAL', 'Give the photographer a shot list, including a group speaker shot on stage at the end.', '2022', 'OPEN');

INSERT INTO swag_item (name, in_stock, reorder_below, notes) VALUES
('Pre-packed tote bag (charger, 2 stickers, lanyard)', 72, NULL, '2022 stock take from a quick count of the pre-packed bags. Not sure every bag has stickers and a lanyard.');
