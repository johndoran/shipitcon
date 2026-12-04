package com.shipitcon.repository;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

import java.util.List;
import java.util.Optional;

/** Rows that belong to one edition: always looked up with the event, so one edition's URL can't reach another's row. */
@NoRepositoryBean
public interface EventScopedRepository<T> extends JpaRepository<T, Long> {

    List<T> findByEventId(Long eventId, Sort sort);

    Optional<T> findByIdAndEventId(Long id, Long eventId);
}
