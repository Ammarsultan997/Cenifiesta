package com.simplilearn.capstone2.dao;

import com.simplilearn.capstone2.entity.Salle;
import com.simplilearn.capstone2.entity.Seat;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface SeatDao extends CrudRepository<Seat, Integer> {
    List<Seat> findBySalle(Salle salle);
    List<Seat> findBySeatStateAndReservedAtBefore(String seatState, LocalDateTime reservedAt);

    @Query("SELECT s.salle.salleId, COUNT(s) FROM Seat s WHERE s.seatState = :bookedState GROUP BY s.salle.salleId")
    List<Object[]> countBookedSeatsBySalleId(@Param("bookedState") String bookedState);
}