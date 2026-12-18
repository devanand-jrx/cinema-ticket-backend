package in.tdb.cinema.booking;

import in.tdb.cinema.common.ApiException;
import in.tdb.cinema.screening.Screening;
import in.tdb.cinema.screening.ScreeningService;
import in.tdb.cinema.screening.SeatCode;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingService {

    private final BookingRepository bookings;
    private final ScreeningService screenings;
    private final Clock clock;
    private final ZoneId zone;

    public BookingService(BookingRepository bookings, ScreeningService screenings, Clock clock,
                          ZoneId businessZone) {
        this.bookings = bookings;
        this.screenings = screenings;
        this.clock = clock;
        this.zone = businessZone;
    }

    @Transactional
    public BookingResponse create(Long screeningId, CreateBookingRequest request) {
        List<SeatCode> seats = parseDistinct(request.seats());
        Screening screening = screenings.get(screeningId);
        Instant now = clock.instant();
        if (!screening.isActive()) {
            throw ApiException.conflict("SCREENING_INACTIVE", "Screening " + screeningId + " is not open for booking");
        }
        if (screening.hasStartedAt(now)) {
            throw ApiException.conflict("SCREENING_STARTED", "Screening " + screeningId + " has already started");
        }
        List<String> outside = seats.stream().filter(s -> !screening.hasSeat(s)).map(SeatCode::toString).toList();
        if (!outside.isEmpty()) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "SEAT_OUTSIDE_LAYOUT",
                    "Seats not in this screening's layout: " + String.join(", ", outside));
        }
        Booking booking = new Booking(screening, request.customerName().trim(), request.phone(), now);
        seats.forEach(seat -> booking.addSeat(seat.toString(), screening.getTicketPrice()));
        return BookingResponse.from(bookings.save(booking), zone);
    }

    @Transactional(readOnly = true)
    public BookingResponse get(Long id) {
        return bookings.findDetailedById(id).map(b -> BookingResponse.from(b, zone))
                .orElseThrow(() -> ApiException.notFound("Booking", id));
    }

    @Transactional(readOnly = true)
    public BookingPage search(BookingSearch search) {
        List<Booking> rows = bookings.findBy(search.toSpecification(zone),
                q -> q.sortBy(Sort.by(Sort.Direction.DESC, "id")).limit(search.size() + 1).all());
        boolean hasMore = rows.size() > search.size();
        List<Booking> page = hasMore ? rows.subList(0, search.size()) : rows;
        Long nextCursor = hasMore ? page.get(page.size() - 1).getId() : null;
        return new BookingPage(page.stream().map(b -> BookingResponse.from(b, zone)).toList(), nextCursor);
    }

    private static List<SeatCode> parseDistinct(List<String> raw) {
        List<String> invalid = new ArrayList<>();
        Set<SeatCode> seats = new LinkedHashSet<>();
        Set<String> duplicates = new LinkedHashSet<>();
        for (String value : raw) {
            SeatCode.parse(value).ifPresentOrElse(seat -> {
                if (!seats.add(seat)) {
                    duplicates.add(seat.toString());
                }
            }, () -> invalid.add(value));
        }
        if (!invalid.isEmpty()) {
            throw ApiException.badRequest("INVALID_SEAT",
                    "Seat ids must be a row letter and a number, e.g. B4: " + String.join(", ", invalid));
        }
        if (!duplicates.isEmpty()) {
            throw ApiException.badRequest("DUPLICATE_SEAT", "Seats requested more than once: " + String.join(", ", duplicates));
        }
        return List.copyOf(seats);
    }
}
