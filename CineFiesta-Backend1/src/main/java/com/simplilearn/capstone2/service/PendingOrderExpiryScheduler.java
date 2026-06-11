package com.simplilearn.capstone2.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Cancels Pending orders that are older than app.order.pending-expiry-minutes (default 5).
 * Frees seats so they can be booked by others if payment was never completed.
 */
@Component
public class PendingOrderExpiryScheduler {

    private static final Logger log = LoggerFactory.getLogger(PendingOrderExpiryScheduler.class);

    @Autowired
    private OrderDetailService orderDetailService;

    @Scheduled(fixedRate = 60000)
    public void expirePendingOrders() {
        try {
            int expired = orderDetailService.expirePendingOrdersOlderThanThreshold();
            if (expired > 0) {
                log.info("Expired {} pending order(s) (payment not completed in time).", expired);
            }
        } catch (Exception e) {
            log.warn("Pending order expiry job failed: {}", e.getMessage());
        }
    }
}
