package in.tdb.cinema.booking;

import java.util.List;

public record BookingPage(List<BookingResponse> items, Long nextCursor) {
}
