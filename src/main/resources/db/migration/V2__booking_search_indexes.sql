CREATE INDEX idx_screening_hall_starts ON screening (hall, starts_at, id);

DROP INDEX idx_booking_screening;
CREATE INDEX idx_booking_screening_id ON booking (screening_id, id);

CREATE INDEX idx_booking_phone_id ON booking (phone, id);
