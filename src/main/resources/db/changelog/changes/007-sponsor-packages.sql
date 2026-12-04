--liquibase formatted sql

--changeset shipitcon:007-sponsor-packages
-- The standard packages, editable on the Sponsor packages page instead of fixed in code: one row per benefit, for one
-- level or one named sponsorship. Shared by every event. Changing a row doesn't touch benefits already added to a sponsor.

CREATE TABLE package_benefit (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tier VARCHAR(30),
    named_sponsorship VARCHAR(30),
    what VARCHAR(300) NOT NULL,
    days_before INT NOT NULL
) DEFAULT CHARSET=utf8mb4;

INSERT INTO package_benefit (tier, named_sponsorship, what, days_before) VALUES
    ('PLATINUM', NULL, 'Logo on the website', 60),
    ('PLATINUM', NULL, 'Thank-you post on social media', 30),
    ('PLATINUM', NULL, 'A stand at the event', 14),
    ('PLATINUM', NULL, '4 free tickets', 21),
    ('PLATINUM', NULL, 'Logo on the rolling slides between talks', 7),
    ('PLATINUM', NULL, 'Thanked by name in the opening and closing', 0),
    ('GOLD', NULL, 'Logo on the website', 60),
    ('GOLD', NULL, 'Thank-you post on social media', 30),
    ('GOLD', NULL, '2 free tickets', 21),
    ('GOLD', NULL, 'Logo on the rolling slides between talks', 7),
    ('GOLD', NULL, 'Thanked by name in the opening and closing', 0),
    ('COMMUNITY_PARTNER', NULL, 'Logo on the website', 60),
    ('COMMUNITY_PARTNER', NULL, 'Logo on the rolling slides between talks', 7),
    ('COMMUNITY_PARTNER', NULL, 'A Community Spotlight slide', 7),
    ('IN_KIND', NULL, 'Logo on the website', 60),
    ('IN_KIND', NULL, 'Logo on the rolling slides between talks', 7),
    (NULL, 'AFTER_PARTY', 'Named on the after-party slide', 7),
    (NULL, 'AFTER_PARTY', 'Thanked on stage when the after party is announced', 0),
    (NULL, 'LUNCH_AND_LEARN', 'Lunch and Learn at their stand over lunch', 14),
    (NULL, 'LUNCH_AND_LEARN', 'Their own Lunch and Learn slide', 7),
    (NULL, 'COMMUNITY_AWARDS', 'Named on the Community Champion Awards slide', 7),
    (NULL, 'COMMUNITY_AWARDS', 'On stage to present the Community Champion Awards', 0),
    (NULL, 'HOSPITALITY', 'Their own Hospitality Sponsor slide', 7),
    (NULL, 'FINANCIAL_ASSISTANCE', 'Their own Financial Assistance Sponsor slide', 7);
