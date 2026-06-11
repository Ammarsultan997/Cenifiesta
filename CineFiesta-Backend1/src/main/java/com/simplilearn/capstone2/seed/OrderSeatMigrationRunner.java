package com.simplilearn.capstone2.seed;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * One-time migration: copies seat.order_id into order_detail_seats so that after
 * switching to ManyToMany, existing bookings are preserved. Runs only when
 * order_detail_seats is empty. Safe to run when seat table no longer has order_id.
 */
@Component
@Order(50)
public class OrderSeatMigrationRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(OrderSeatMigrationRunner.class);

    private final JdbcTemplate jdbcTemplate;

    public OrderSeatMigrationRunner(org.springframework.jdbc.core.JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            Long joinCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM order_detail_seats", Long.class);
            if (joinCount != null && joinCount > 0) {
                return;
            }
        } catch (Exception e) {
            log.debug("order_detail_seats not yet created or not accessible: {}", e.getMessage());
            return;
        }
        try {
            Integer updated = jdbcTemplate.update(
                    "INSERT INTO order_detail_seats (order_id, seat_id) SELECT order_id, seat_id FROM seat WHERE order_id IS NOT NULL");
            if (updated != null && updated > 0) {
                log.info("Migrated {} seat-order links into order_detail_seats.", updated);
            }
        } catch (Exception e) {
            log.debug("Migration from seat.order_id skipped (column may not exist): {}", e.getMessage());
        }
    }
}
