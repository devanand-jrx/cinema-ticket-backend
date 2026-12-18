package in.tdb.cinema.screening;

import in.tdb.cinema.common.ApiException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ScreeningService {

    private final ScreeningRepository screenings;
    private final Clock clock;
    private final ZoneId zone;

    public ScreeningService(ScreeningRepository screenings, Clock clock, ZoneId businessZone) {
        this.screenings = screenings;
        this.clock = clock;
        this.zone = businessZone;
    }

    @Transactional
    public ScreeningResponse create(ScreeningRequest request) {
        Instant now = clock.instant();
        Instant startsAt = request.startsAt().toInstant();
        requireFuture(startsAt, now);
        Screening screening = new Screening(now);
        apply(screening, request, startsAt);
        return ScreeningResponse.from(screenings.save(screening), zone);
    }

    @Transactional
    public ScreeningResponse update(Long id, ScreeningRequest request) {
        Screening screening = get(id);
        Instant startsAt = request.startsAt().toInstant();
        if (!startsAt.equals(screening.getStartsAt())) {
            requireFuture(startsAt, clock.instant());
        }
        if (!screening.hasLayout(request.rows(), request.seatsPerRow()) && screenings.hasBookings(id)) {
            throw ApiException.conflict("LAYOUT_LOCKED",
                    "Screening " + id + " already has bookings; its seat layout can't change");
        }
        apply(screening, request, startsAt);
        return ScreeningResponse.from(screening, zone);
    }

    @Transactional(readOnly = true)
    public ScreeningResponse find(Long id) {
        return ScreeningResponse.from(get(id), zone);
    }

    public Screening get(Long id) {
        return screenings.findById(id).orElseThrow(() -> ApiException.notFound("Screening", id));
    }

    private static void requireFuture(Instant startsAt, Instant now) {
        if (!startsAt.isAfter(now)) {
            throw ApiException.badRequest("START_IN_PAST", "Screening start time must be in the future");
        }
    }

    private static void apply(Screening screening, ScreeningRequest r, Instant startsAt) {
        screening.update(r.movieTitle().trim(), r.hall().trim(), startsAt, r.rows(), r.seatsPerRow(),
                r.ticketPrice(), r.active());
    }
}
