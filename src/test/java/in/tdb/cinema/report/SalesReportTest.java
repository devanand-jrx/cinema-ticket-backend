package in.tdb.cinema.report;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import in.tdb.cinema.support.IntegrationTest;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class SalesReportTest extends IntegrationTest {

    private JsonNode report(String hall, String date) {
        return get("/api/reports/sales?hall=" + hall + "&date=" + date).getBody();
    }

    @Test
    void screeningAt0015IstBelongsToThatCalendarDate() {
        String hall = uniqueHall();
        long afterMidnight = createScreening(hall, OffsetDateTime.parse("2026-12-21T00:15:00+05:30"), "180.00");
        long beforeMidnight = createScreening(hall, OffsetDateTime.parse("2026-12-20T23:50:00+05:30"), "180.00");
        book(afterMidnight, "A1");
        book(beforeMidnight, "A1", "A2");

        JsonNode twentyFirst = report(hall, "2026-12-21");
        JsonNode twentieth = report(hall, "2026-12-20");

        assertThat(twentyFirst.get("screenings").findValues("screeningId")).extracting(JsonNode::asLong).containsExactly(afterMidnight);
        assertThat(twentyFirst.get("screenings").get(0).get("startsAt").asText()).isEqualTo("2026-12-21T00:15:00+05:30");
        assertThat(twentyFirst.get("totalSeatsSold").asLong()).isEqualTo(1);
        assertThat(twentieth.get("screenings").findValues("screeningId")).extracting(JsonNode::asLong).containsExactly(beforeMidnight);
        assertThat(twentieth.get("totalSeatsSold").asLong()).isEqualTo(2);
    }

    @Test
    void grandTotalEqualsTheSumOfScreeningTotalsToThePaisa() {
        String hall = uniqueHall();
        long matinee = createScreening(hall, OffsetDateTime.parse("2026-12-20T14:00:00+05:30"), "99.99");
        long evening = createScreening(hall, EVENING_SHOW, "180.50");
        long late = createScreening(hall, OffsetDateTime.parse("2026-12-20T22:00:00+05:30"), "150.00");
        book(matinee, "A1", "A2", "A3");
        book(evening, "B1");
        book(evening, "B2");

        JsonNode report = report(hall, "2026-12-20");

        JsonNode lines = report.get("screenings");
        assertThat(lines.findValues("screeningId")).extracting(JsonNode::asLong).containsExactly(matinee, evening, late);
        assertThat(lines.findValues("seatsSold")).extracting(JsonNode::asLong).containsExactly(3L, 2L, 0L);
        assertThat(money(lines.get(0).get("amount"))).isEqualByComparingTo("299.97");
        assertThat(money(lines.get(1).get("amount"))).isEqualByComparingTo("361.00");
        assertThat(money(lines.get(2).get("amount"))).isEqualByComparingTo("0.00");
        BigDecimal sumOfLines = lines.findValues("amount").stream().map(n -> new BigDecimal(n.asText())).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(money(report.get("totalAmount"))).isEqualByComparingTo(sumOfLines).isEqualByComparingTo("660.97");
        assertThat(report.get("totalSeatsSold").asLong()).isEqualTo(5);
    }

    @Test
    void amountsUseThePriceCapturedAtBookingTime() {
        String hall = uniqueHall();
        long screeningId = createScreening(hall, EVENING_SHOW, "180.00");
        book(screeningId, "C1", "C2");

        put("/api/screenings/" + screeningId, screeningBody(hall, EVENING_SHOW, "250.00", true));
        book(screeningId, "C3");

        assertThat(money(report(hall, "2026-12-20").get("totalAmount"))).isEqualByComparingTo("610.00");
    }

    @Test
    void otherHallsAndDaysWithNoScreeningsGiveAnEmptyReport() {
        String hall = uniqueHall();
        book(createScreening(uniqueHall(), EVENING_SHOW, "180.00"), "A1");

        JsonNode report = report(hall, "2026-12-20");

        assertThat(report.get("screenings")).isEmpty();
        assertThat(report.get("totalSeatsSold").asLong()).isZero();
        assertThat(money(report.get("totalAmount"))).isEqualByComparingTo("0.00");
    }

    @Test
    void missingOrMalformedParametersAreRejected() {
        ResponseEntity<JsonNode> noDate = get("/api/reports/sales?hall=" + uniqueHall());
        ResponseEntity<JsonNode> badDate = get("/api/reports/sales?hall=" + uniqueHall() + "&date=20-12-2026");
        ResponseEntity<JsonNode> blankHall = get("/api/reports/sales?hall=&date=2026-12-20");

        assertThat(noDate.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(badDate.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(blankHall.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }
}
