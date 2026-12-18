package in.tdb.cinema.report;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public record SalesReport(String hall, LocalDate date, List<Line> screenings, long totalSeatsSold,
                          BigDecimal totalAmount) {

    public record Line(Long screeningId, String movieTitle, OffsetDateTime startsAt, long seatsSold,
                       BigDecimal amount) {
    }
}
