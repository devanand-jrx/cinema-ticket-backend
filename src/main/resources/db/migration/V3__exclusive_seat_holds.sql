ALTER TABLE booking_seat ADD COLUMN screening_id BIGINT;
UPDATE booking_seat bs SET screening_id = (SELECT b.screening_id FROM booking b WHERE b.id = bs.booking_id);
ALTER TABLE booking_seat ALTER COLUMN screening_id SET NOT NULL;
ALTER TABLE booking_seat ADD CONSTRAINT fk_booking_seat_screening FOREIGN KEY (screening_id) REFERENCES screening (id);

ALTER TABLE booking_seat ADD COLUMN held BOOLEAN;
UPDATE booking_seat SET held = TRUE;
ALTER TABLE booking_seat ADD CONSTRAINT ck_booking_seat_held CHECK (held = TRUE);
ALTER TABLE booking_seat ADD CONSTRAINT uq_booking_seat_held UNIQUE (screening_id, seat_code, held);
