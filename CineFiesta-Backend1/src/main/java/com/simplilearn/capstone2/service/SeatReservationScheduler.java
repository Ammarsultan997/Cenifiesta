package com.simplilearn.capstone2.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class SeatReservationScheduler {

    @Autowired
    private SeatService seatService;

    @Scheduled(fixedRate = 60000)
    public void releaseExpiredReservations() {
        seatService.releaseExpiredReservations();
    }
}
