package in.tdb.cinema.screening;

import java.math.BigDecimal;
import java.time.Instant;

public record ScreeningResponse(Long id, String movieTitle, String hall, Instant startsAt, int rows,
                                int seatsPerRow, BigDecimal ticketPrice, boolean active) {

    static ScreeningResponse from(Screening s) {
        return new ScreeningResponse(s.getId(), s.getMovieTitle(), s.getHall(), s.getStartsAt(), s.getRows(),
                s.getSeatsPerRow(), s.getTicketPrice(), s.isActive());
    }
}
