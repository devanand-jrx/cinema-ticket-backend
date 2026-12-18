package in.tdb.cinema.report;

import java.math.BigDecimal;

public record ScreeningSales(Long screeningId, Long seatsSold, BigDecimal amount) {
}
