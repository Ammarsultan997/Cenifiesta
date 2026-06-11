package com.simplilearn.capstone2.dao;

import com.simplilearn.capstone2.entity.MovieTickets;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import javax.persistence.LockModeType;
import javax.persistence.QueryHint;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface MovieTicketDao extends CrudRepository<MovieTickets, Integer> {

	/** Serializes {@code placeOrder} for the same showtime to prevent duplicate pending rows from double-submit races. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@QueryHints({
			// Fail fast instead of hanging the whole web app when another transaction holds the row lock.
			@QueryHint(name = "javax.persistence.lock.timeout", value = "0")
	})
	@Query("SELECT t FROM MovieTickets t WHERE t.ticketId = :id")
	Optional<MovieTickets> findByIdForUpdate(@Param("id") Integer id);

	List<MovieTickets> findByShowTimeBetweenOrderByShowTimeAsc(LocalDateTime start, LocalDateTime end);

	List<MovieTickets> findAllByOrderByShowTimeAsc();
}
