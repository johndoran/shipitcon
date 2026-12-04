--liquibase formatted sql

--changeset shipitcon:005-sponsor-benefits
-- What each sponsor gets for their money (logo on the website, a stand, tickets…), one row per benefit, tracked until
-- it's delivered. Rows usually start from the standard package for the sponsor's tier and are edited to what was sold.

CREATE TABLE sponsor_benefit (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_id BIGINT NOT NULL,
    sponsor_id BIGINT NOT NULL,
    what VARCHAR(300) NOT NULL,
    status VARCHAR(20) NOT NULL,
    due_on DATE,
    owner_id BIGINT,
    notes VARCHAR(2000),
    CONSTRAINT fk_sponsor_benefit_event FOREIGN KEY (event_id) REFERENCES event (id) ON DELETE CASCADE,
    CONSTRAINT fk_sponsor_benefit_sponsor FOREIGN KEY (sponsor_id) REFERENCES sponsor (id) ON DELETE CASCADE,
    CONSTRAINT fk_sponsor_benefit_owner FOREIGN KEY (owner_id) REFERENCES organiser (id) ON DELETE SET NULL
) DEFAULT CHARSET=utf8mb4;

CREATE INDEX ix_sponsor_benefit_event ON sponsor_benefit (event_id);
CREATE INDEX ix_sponsor_benefit_sponsor ON sponsor_benefit (sponsor_id);
