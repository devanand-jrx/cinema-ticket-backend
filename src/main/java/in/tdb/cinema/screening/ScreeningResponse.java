package in.tdb.cinema.screening;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneId;

public record ScreeningResponse(Long id, String movieTitle, String hall, OffsetDateTime startsAt, int rows,
                                int seatsPerRow, BigDecimal ticketPrice, boolean active) {

    static ScreeningResponse from(Screening s, ZoneId zone) {
        return new ScreeningResponse(s.getId(), s.getMovieTitle(), s.getHall(), s.getStartsAt().atZone(zone).toOffsetDateTime(), s.getRows(),
                s.getSeatsPerRow(), s.getTicketPrice(), s.isActive());
    }
}
