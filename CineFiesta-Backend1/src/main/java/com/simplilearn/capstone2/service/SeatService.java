package com.simplilearn.capstone2.service;

import com.simplilearn.capstone2.dao.MovieTicketDao;
import com.simplilearn.capstone2.dao.OrderDetailDao;
import com.simplilearn.capstone2.dao.SeatDao;
import com.simplilearn.capstone2.entity.MovieTickets;
import com.simplilearn.capstone2.entity.OrderDetail;
import com.simplilearn.capstone2.entity.Salle;
import com.simplilearn.capstone2.entity.Seat;
import com.simplilearn.capstone2.exception.BadRequestException;
import com.simplilearn.capstone2.exception.BookingException;
import com.simplilearn.capstone2.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
public class SeatService {

    @Value("${app.seat.reservation-timeout-minutes:5}")
    private int reservationTimeoutMinutes;

    /** Must match {@link com.simplilearn.capstone2.service.OrderDetailService} pending-expiry rule for seat blocking. */
    @Value("${app.order.pending-expiry-minutes:5}")
    private int pendingOrderExpiryMinutes;

    @Autowired
    private SeatDao seatDao;

    @Autowired
    private MovieTicketDao movieTicketDao;

    @Autowired
    private OrderDetailDao orderDetailDao;

    /**
     * Reserves seats for a specific showtime (ticketId). This prevents "late failures" where a seat appears
     * selectable, but becomes invalid only at checkout, by blocking seats that are already in Pending/Completed
     * orders for this showtime.
     */
    @Transactional
    public void reserveSeatsForShowtime(int ticketId, List<Integer> seatIds, String userName) {
        if (seatIds == null || seatIds.isEmpty()) {
            throw new BadRequestException("No seat IDs provided.");
        }
        // Ensure the showtime exists and gives us the salle
        MovieTickets ticket = movieTicketDao.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found: " + ticketId));
        if (ticket.getShowTime() != null && ticket.getShowTime().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("This showtime has already passed.");
        }
        Salle salle = ticket.getSalle();
        if (salle == null) {
            throw new BadRequestException("Invalid showtime.");
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiryThreshold = now.minusMinutes(reservationTimeoutMinutes);

        List<OrderDetail> ordersWithSeats = orderDetailDao.findByMovieTicket_TicketIdAndOrderStatusIn(
                ticketId, Arrays.asList("Completed", "Pending"));

        List<Seat> seatsToReserve = new ArrayList<>();
        for (Integer id : seatIds) {
            Seat seat = seatDao.findById(id).orElseThrow(() -> new ResourceNotFoundException("Seat not found: " + id));
            if (seat.getSalle() == null || seat.getSalle().getSalleId() != salle.getSalleId()) {
                throw new BookingException("One or more seats are not valid for this showtime. Please select seats again.");
            }
            int seatId = seat.getSeatId();
            for (OrderDetail ord : ordersWithSeats) {
                if (!ord.holdsSeatsForThisShowtime(now, pendingOrderExpiryMinutes)) {
                    continue;
                }
                if (ord.getSeats() == null) continue;
                for (Seat booked : ord.getSeats()) {
                    if (booked != null && booked.getSeatId() == seatId) {
                        throw new BookingException("One or more seats are no longer available. Please choose again.");
                    }
                }
            }
            if (!canReserveSeat(seat, userName, expiryThreshold)) {
                throw new BookingException("One or more seats are no longer available. Please choose again.");
            }
            seatsToReserve.add(seat);
        }

        for (Seat seat : seatsToReserve) {
            seat.setSeatState(Seat.STATE_RESERVED);
            seat.setReservedAt(now);
            seat.setReservedByUserName(userName);
            seatDao.save(seat);
        }
    }

    public Seat saveSeat(Seat seat) {
        return seatDao.save(seat);
    }

    /**
     * Returns all seats for the salle (for displaying the full seat map).
     */
    public List<Seat> getSeatsForSalle(Salle salle) {
        return seatDao.findBySalle(salle);
    }

    /**
     * Returns all seats for the salle of the given showtime ({@code ticketId}), with:
     * <ul>
     *   <li>{@code availableForShowtime} — selectable for this screening: not sold (pending/completed order),
     *       and not held by another user's active short reservation.</li>
     *   <li>{@code seatHeldByYou} — when {@code currentUserName} matches an active RESERVE on this seat (your hold).</li>
     * </ul>
     * If {@code currentUserName} is null (anonymous), any active reservation counts as blocking for everyone.
     */
    public List<Seat> getSeatsAvailableForShowtime(int ticketId, String currentUserName) {
        MovieTickets ticket = movieTicketDao.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found: " + ticketId));
        if (ticket.getShowTime() != null && ticket.getShowTime().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("This showtime has already passed; seat selection is closed.");
        }
        Salle salle = ticket.getSalle();
        if (salle == null) {
            return new ArrayList<>();
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime reservationExpiryThreshold = now.minusMinutes(reservationTimeoutMinutes);
        List<OrderDetail> ordersWithSeats = orderDetailDao.findByMovieTicket_TicketIdAndOrderStatusIn(
                ticketId, Arrays.asList("Completed", "Pending"));
        Set<Integer> bookedSeatIds = buildBookedSeatIdSet(ordersWithSeats, now);

        List<Seat> all = seatDao.findBySalle(salle);
        for (Seat s : all) {
            boolean soldForThisShowtime = bookedSeatIds.contains(s.getSeatId());
            boolean activeHold = isActiveShortReservation(s, reservationExpiryThreshold);
            String holder = s.getReservedByUserName();
            boolean heldByMe = currentUserName != null && activeHold && currentUserName.equals(holder);
            boolean heldBySomeoneElse = activeHold && !heldByMe;

            boolean available;
            if (soldForThisShowtime) {
                available = false;
            } else if (heldBySomeoneElse) {
                available = false;
            } else {
                available = true;
            }
            s.setAvailableForShowtime(available);
            s.setSeatHeldByYou(heldByMe);
        }
        return all;
    }

    /** True while seat_state is RESERVED and the hold is still inside the reservation timeout window. */
    private boolean isActiveShortReservation(Seat seat, LocalDateTime expiryThreshold) {
        if (!Seat.STATE_RESERVED.equals(seat.getSeatState())) {
            return false;
        }
        if (seat.getReservedAt() == null) {
            return false;
        }
        return !seat.getReservedAt().isBefore(expiryThreshold);
    }

    private Set<Integer> buildBookedSeatIdSet(List<OrderDetail> ordersWithSeats, LocalDateTime now) {
        Set<Integer> booked = new HashSet<>();
        if (ordersWithSeats == null || ordersWithSeats.isEmpty()) {
            return booked;
        }
        for (OrderDetail ord : ordersWithSeats) {
            if (ord == null) continue;
            if (!ord.holdsSeatsForThisShowtime(now, pendingOrderExpiryMinutes)) {
                continue;
            }
            if (ord.getSeats() == null) continue;
            for (Seat seat : ord.getSeats()) {
                if (seat != null) booked.add(seat.getSeatId());
            }
        }
        return booked;
    }

    /**
     * Returns seats that are AVAILABLE or (RESERVED and expired).
     * Backward compat: seatState null treated as available.
     */
    public List<Seat> getAvailableSeats(Salle salle) {
        List<Seat> all = seatDao.findBySalle(salle);
        LocalDateTime expiryThreshold = LocalDateTime.now().minusMinutes(reservationTimeoutMinutes);
        List<Seat> available = new ArrayList<>();
        for (Seat s : all) {
            if (isAvailableForBooking(s, expiryThreshold)) {
                available.add(s);
            }
        }
        return available;
    }

    private boolean isAvailableForBooking(Seat s, LocalDateTime expiryThreshold) {
        String state = s.getSeatState();
        if (state == null) {
            return !s.isBooked();
        }
        if (Seat.STATE_AVAILABLE.equals(state)) return true;
        if (Seat.STATE_RESERVED.equals(state) && s.getReservedAt() != null && s.getReservedAt().isBefore(expiryThreshold)) {
            return true;
        }
        return false;
    }

    /**
     * Reserves the given seats for the user. A seat can be reserved if it is available for booking
     * (AVAILABLE or RESERVED and expired), or if it is already RESERVED by this user (re-reserve to refresh timeout),
     * or if it is BOOKED for a different showtime (same physical seat, different screening).
     */
    @Transactional
    public void reserveSeats(List<Integer> seatIds, String userName) {
        if (seatIds == null || seatIds.isEmpty()) {
            throw new BadRequestException("No seat IDs provided.");
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiryThreshold = now.minusMinutes(reservationTimeoutMinutes);
        List<Seat> seats = new ArrayList<>();
        for (Integer id : seatIds) {
            Seat seat = seatDao.findById(id).orElseThrow(() -> new ResourceNotFoundException("Seat not found: " + id));
            if (!canReserveSeat(seat, userName, expiryThreshold)) {
                throw new BookingException("One or more seats are no longer available. Please choose again.");
            }
            seats.add(seat);
        }
        for (Seat seat : seats) {
            seat.setSeatState(Seat.STATE_RESERVED);
            seat.setReservedAt(now);
            seat.setReservedByUserName(userName);
            seatDao.save(seat);
        }
    }

    /**
     * True if the seat can be reserved: available for booking, already reserved by this user (re-reserve),
     * or BOOKED for another showtime (same physical seat can be sold for different showtimes).
     */
    private boolean canReserveSeat(Seat seat, String userName, LocalDateTime expiryThreshold) {
        if (isAvailableForBooking(seat, expiryThreshold)) {
            return true;
        }
        if (Seat.STATE_RESERVED.equals(seat.getSeatState()) && userName.equals(seat.getReservedByUserName())) {
            return true;
        }
        if (Seat.STATE_BOOKED.equals(seat.getSeatState())) {
            return true; // booked for another showtime; can be reserved for this one
        }
        return false;
    }

    @Transactional
    public void releaseSeats(List<Integer> seatIds) {
        if (seatIds == null) return;
        for (Integer id : seatIds) {
            Optional<Seat> opt = seatDao.findById(id);
            if (opt.isPresent()) {
                Seat seat = opt.get();
                if (Seat.STATE_RESERVED.equals(seat.getSeatState())) {
                    seat.setSeatState(Seat.STATE_AVAILABLE);
                    seat.setReservedAt(null);
                    seat.setReservedByUserName(null);
                    seatDao.save(seat);
                }
            }
        }
    }

    public void bookSeats(List<Seat> seats, OrderDetail order) {
        if (order.getSeats() == null) {
            order.setSeats(new ArrayList<>());
        }
        for (Seat seat : seats) {
            if (!order.getSeats().contains(seat)) {
                order.getSeats().add(seat);
            }
            seat.setSeatState(Seat.STATE_AVAILABLE);
            seat.setReservedAt(null);
            seat.setReservedByUserName(null);
            seatDao.save(seat);
        }
    }

    /**
     * Validates that all given seat IDs are still reserved for the current user
     * for this showtime (ticket). Throws if any seat is not reserved or not for this user/salle.
     */
    public void validateSeatsForUser(int ticketId, List<Integer> seatIds, String userName) {
        if (seatIds == null || seatIds.isEmpty()) {
            throw new BadRequestException("No seats to validate.");
        }
        MovieTickets ticket = movieTicketDao.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found: " + ticketId));
        if (ticket.getShowTime() != null && ticket.getShowTime().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("This showtime has already passed.");
        }
        Salle salle = ticket.getSalle();
        if (salle == null) {
            throw new BadRequestException("Invalid showtime.");
        }
        int salleId = salle.getSalleId();
        for (Integer seatId : seatIds) {
            Seat seat = seatDao.findById(seatId).orElseThrow(() -> new ResourceNotFoundException("Seat not found: " + seatId));
            if (seat.getSalle() == null || seat.getSalle().getSalleId() != salleId) {
                throw new BookingException("One or more seats are not valid for this showtime. Please select seats again.");
            }
            if (!Seat.STATE_RESERVED.equals(seat.getSeatState())) {
                throw new BookingException("One or more seats are no longer reserved. Please select seats again.");
            }
            if (!userName.equals(seat.getReservedByUserName())) {
                throw new BookingException("One or more seats are no longer reserved for you. Please select seats again.");
            }
        }
    }

    @Transactional
    public void releaseExpiredReservations() {
        LocalDateTime expiryThreshold = LocalDateTime.now().minusMinutes(reservationTimeoutMinutes);
        List<Seat> expired = seatDao.findBySeatStateAndReservedAtBefore(Seat.STATE_RESERVED, expiryThreshold);
        for (Seat s : expired) {
            s.setSeatState(Seat.STATE_AVAILABLE);
            s.setReservedAt(null);
            s.setReservedByUserName(null);
            seatDao.save(s);
        }
    }
}