package com.simplilearn.capstone2.controller;

import com.simplilearn.capstone2.configuration.JwtRequestFilter;
import com.simplilearn.capstone2.entity.Salle;
import com.simplilearn.capstone2.entity.Seat;
import com.simplilearn.capstone2.service.SeatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class SeatController {

    @Autowired
    private SeatService seatService;

    @GetMapping("/seats/available/{salleId}")
    public List<Seat> getAvailableSeats(@PathVariable int salleId) {
        Salle salle = new Salle();
        salle.setSalleId(salleId);
        return seatService.getAvailableSeats(salle);
    }

    @GetMapping("/seats/salle/{salleId}")
    public List<Seat> getSeatsForSalle(@PathVariable int salleId) {
        Salle salle = new Salle();
        salle.setSalleId(salleId);
        return seatService.getSeatsForSalle(salle);
    }

    @GetMapping("/seats/available-for-showtime/{ticketId}")
    public List<Seat> getSeatsAvailableForShowtime(@PathVariable int ticketId) {
        return seatService.getSeatsAvailableForShowtime(ticketId, resolveOptionalCurrentUsername());
    }

    /** Prefer Spring Security (thread-safe); avoid static JWT username from filters. */
    private static String resolveOptionalCurrentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return null;
        }
        Object principal = auth.getPrincipal();
        if (principal instanceof UserDetails) {
            return ((UserDetails) principal).getUsername();
        }
        return principal != null ? principal.toString() : null;
    }

    @PreAuthorize("hasAnyRole('User','Admin','ManagerFull','ManagerLimited')")
    @PostMapping("/seats/reserve")
    public ResponseEntity<?> reserveSeats(@RequestBody List<Integer> seatIds) {
        String currentUser = JwtRequestFilter.CURRENT_USER;
        if (currentUser == null || currentUser.isEmpty()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", "Please log in with a user account to book tickets."));
        }
        seatService.reserveSeats(seatIds, currentUser);
        return ResponseEntity.ok().build();
    }

    @PreAuthorize("hasAnyRole('User','Admin','ManagerFull','ManagerLimited')")
    @PostMapping("/seats/reserve-for-showtime")
    public ResponseEntity<?> reserveSeatsForShowtime(@RequestBody ReserveForShowtimeRequest request) {
        String currentUser = JwtRequestFilter.CURRENT_USER;
        if (currentUser == null || currentUser.isEmpty()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", "Please log in with a user account to book tickets."));
        }
        seatService.reserveSeatsForShowtime(request.getTicketId(), request.getSeatIds(), currentUser);
        return ResponseEntity.ok().build();
    }

    @PreAuthorize("hasAnyRole('User','Admin','ManagerFull','ManagerLimited')")
    @PostMapping("/seats/release")
    public void releaseSeats(@RequestBody List<Integer> seatIds) {
        seatService.releaseSeats(seatIds);
    }

    @PreAuthorize("hasAnyRole('User','Admin','ManagerFull','ManagerLimited')")
    @PostMapping("/seats/validate-reservation")
    public ResponseEntity<?> validateReservation(@RequestBody ValidateReservationRequest request) {
        String currentUser = JwtRequestFilter.CURRENT_USER;
        if (currentUser == null || currentUser.isEmpty()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", "Please log in to continue."));
        }
        seatService.validateSeatsForUser(request.getTicketId(), request.getSeatIds(), currentUser);
        return ResponseEntity.ok().build();
    }
}

class ReserveForShowtimeRequest {
    private int ticketId;
    private java.util.List<Integer> seatIds;

    public int getTicketId() { return ticketId; }
    public void setTicketId(int ticketId) { this.ticketId = ticketId; }
    public java.util.List<Integer> getSeatIds() { return seatIds; }
    public void setSeatIds(java.util.List<Integer> seatIds) { this.seatIds = seatIds; }
}

class ValidateReservationRequest {
    private int ticketId;
    private java.util.List<Integer> seatIds;

    public int getTicketId() { return ticketId; }
    public void setTicketId(int ticketId) { this.ticketId = ticketId; }
    public java.util.List<Integer> getSeatIds() { return seatIds; }
    public void setSeatIds(java.util.List<Integer> seatIds) { this.seatIds = seatIds; }
}