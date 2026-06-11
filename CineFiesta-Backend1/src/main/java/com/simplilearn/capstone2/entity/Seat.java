package com.simplilearn.capstone2.entity;

import javax.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;

import java.time.LocalDateTime;

@Entity
public class Seat {

    public static final String STATE_AVAILABLE = "AVAILABLE";
    public static final String STATE_RESERVED = "RESERVED";
    public static final String STATE_BOOKED = "BOOKED";

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private int seatId;
    private String seatNumber;
    private Integer rowIndex;
    private Integer colIndex;
    private String seatState;
    private LocalDateTime reservedAt;
    private String reservedByUserName;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "salle_id")
    @JsonIgnore
    private Salle salle;

    /** Transient: set by service for showtime-scoped availability (not persisted). */
    @Transient
    private Boolean availableForShowtime;

    /** Transient: true when this seat is RESERVED for the current user (short hold) for the seat map UI. */
    @Transient
    private Boolean seatHeldByYou;

    // Constructors
    public Seat() {}

    public Seat(String seatNumber, Salle salle) {
        this.seatNumber = seatNumber;
        this.salle = salle;
        this.seatState = STATE_AVAILABLE;
    }

    // Getters and Setters
    public int getSeatId() { return seatId; }
    public void setSeatId(int seatId) { this.seatId = seatId; }
    public String getSeatNumber() { return seatNumber; }
    public void setSeatNumber(String seatNumber) { this.seatNumber = seatNumber; }
    public Integer getRowIndex() { return rowIndex; }
    public void setRowIndex(Integer rowIndex) { this.rowIndex = rowIndex; }
    public Integer getColIndex() { return colIndex; }
    public void setColIndex(Integer colIndex) { this.colIndex = colIndex; }
    /** Derived from seat_state (3NF: no redundant is_booked column). */
    public boolean isBooked() { return STATE_BOOKED.equals(this.seatState); }
    public String getSeatState() { return seatState; }
    public void setSeatState(String seatState) { this.seatState = seatState; }
    public LocalDateTime getReservedAt() { return reservedAt; }
    public void setReservedAt(LocalDateTime reservedAt) { this.reservedAt = reservedAt; }
    public String getReservedByUserName() { return reservedByUserName; }
    public void setReservedByUserName(String reservedByUserName) { this.reservedByUserName = reservedByUserName; }
    public Salle getSalle() { return salle; }
    public void setSalle(Salle salle) { this.salle = salle; }
    public Boolean getAvailableForShowtime() { return availableForShowtime; }
    public void setAvailableForShowtime(Boolean availableForShowtime) { this.availableForShowtime = availableForShowtime; }
    public Boolean getSeatHeldByYou() { return seatHeldByYou; }
    public void setSeatHeldByYou(Boolean seatHeldByYou) { this.seatHeldByYou = seatHeldByYou; }
}