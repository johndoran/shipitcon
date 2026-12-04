package com.shipitcon.repository;

import com.shipitcon.entity.SpeakerDinner;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SpeakerDinnerRepository extends JpaRepository<SpeakerDinner, Long> {

    Optional<SpeakerDinner> findByEventId(Long eventId);
}
