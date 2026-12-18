package in.tdb.cinema.report;

import in.tdb.cinema.booking.BookingStatus;
import in.tdb.cinema.screening.Screening;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SalesReportService {

    private static final BigDecimal NO_SALES = new BigDecimal("0.00");

    private final SalesQueries queries;
    private final ZoneId zone;

    public SalesReportService(SalesQueries queries, ZoneId businessZone) {
        this.queries = queries;
        this.zone = businessZone;
    }

    @Transactional(readOnly = true)
    public SalesReport report(String hall, LocalDate date) {
        List<Screening> screenings = queries.screeningsStartingBetween(hall,
                date.atStartOfDay(zone).toInstant(), date.plusDays(1).atStartOfDay(zone).toInstant());
        Map<Long, ScreeningSales> sales = screenings.isEmpty() ? Map.of()
                : queries.salesByScreening(screenings.stream().map(Screening::getId).toList(), BookingStatus.ACTIVE)
                        .stream().collect(Collectors.toMap(ScreeningSales::screeningId, Function.identity()));

        List<SalesReport.Line> lines = screenings.stream().map(s -> {
            ScreeningSales sold = sales.get(s.getId());
            return new SalesReport.Line(s.getId(), s.getMovieTitle(), s.getStartsAt().atZone(zone).toOffsetDateTime(),
                    sold == null ? 0 : sold.seatsSold(), sold == null ? NO_SALES : sold.amount());
        }).toList();

        long totalSeats = lines.stream().mapToLong(SalesReport.Line::seatsSold).sum();
        BigDecimal totalAmount = lines.stream().map(SalesReport.Line::amount).reduce(NO_SALES, BigDecimal::add);
        return new SalesReport(hall, date, lines, totalSeats, totalAmount);
    }
}
