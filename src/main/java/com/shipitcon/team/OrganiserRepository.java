package com.shipitcon.team;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OrganiserRepository extends JpaRepository<Organiser, Long> {

    Optional<Organiser> findByUsername(String username);

    boolean existsByUsername(String username);

    List<Organiser> findAllByOrderByDisplayNameAsc();
}
