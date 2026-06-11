-- Run against cinefiesta_db1 after Hibernate adds ticket_active (fixes all-false legacy rows).
UPDATE order_detail SET ticket_active = 1 WHERE order_status IN ('Pending', 'Completed');
UPDATE order_detail SET ticket_active = 0 WHERE order_status = 'Canceled';
ALTER TABLE order_detail MODIFY COLUMN ticket_active bit(1) NOT NULL DEFAULT 1;

-- Legacy Seat.order_id: app uses order_detail_seats only; drop unused FK/column when safe.
ALTER TABLE seat DROP FOREIGN KEY FK15ld43b8jfp8nru0npdm8p4i7;
ALTER TABLE seat DROP COLUMN order_id;
