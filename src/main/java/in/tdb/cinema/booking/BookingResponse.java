package in.tdb.cinema.booking;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record BookingResponse(Long id, Long screeningId, String movieTitle, String hall, Instant startsAt,
                              String customerName, String phone, BookingStatus status, List<Seat> seats,
                              BigDecimal totalAmount, Instant createdAt) {

    public record Seat(String seat, BigDecimal price) {
    }

    static BookingResponse from(Booking b) {
        var s = b.getScreening();
        List<Seat> seats = b.getSeats().stream().map(x -> new Seat(x.getSeatCode(), x.getPrice())).toList();
        return new BookingResponse(b.getId(), s.getId(), s.getMovieTitle(), s.getHall(), s.getStartsAt(),
                b.getCustomerName(), b.getPhone(), b.getStatus(), seats, b.getTotalAmount(), b.getCreatedAt());
    }
}
