package in.tdb.cinema.booking;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import in.tdb.cinema.support.IntegrationTest;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class CancelBookingTest extends IntegrationTest {

    private ResponseEntity<JsonNode> cancel(long bookingId) {
        return post("/api/bookings/" + bookingId + "/cancel", null);
    }

    private JsonNode sales(String hall) {
        return get("/api/reports/sales?hall=" + hall + "&date=" + EVENING_SHOW.toLocalDate()).getBody();
    }

    @Test
    void cancellingATwoSeatBookingFreesBothSeatsAndRemoves360FromSales() {
        String hall = uniqueHall();
        long screeningId = createScreening(hall, EVENING_SHOW, "180.00");
        long pair = book(screeningId, "A1", "A2").getBody().get("id").asLong();
        book(screeningId, "B1");
        assertThat(money(sales(hall).get("totalAmount"))).isEqualByComparingTo("540.00");

        ResponseEntity<JsonNode> cancelled = cancel(pair);

        assertThat(cancelled.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(cancelled.getBody().get("status").asText()).isEqualTo("CANCELLED");
        assertThat(cancelled.getBody().get("cancelledAt").asText()).isEqualTo(NOW.toInstant().toString());
        JsonNode after = sales(hall);
        assertThat(money(after.get("totalAmount"))).isEqualByComparingTo("180.00");
        assertThat(after.get("totalSeatsSold").asLong()).isEqualTo(1);
        assertThat(book(screeningId, "A1").getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(book(screeningId, "A2").getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void repeatedCancellationDoesNotChangeTotalsOrReleaseSeatsAgain() {
        String hall = uniqueHall();
        long screeningId = createScreening(hall, EVENING_SHOW, "180.00");
        long first = book(screeningId, "C1").getBody().get("id").asLong();
        cancel(first);
        long rebooked = book(screeningId, "C1").getBody().get("id").asLong();
        clock.set(NOW.plusHours(1).toInstant());

        ResponseEntity<JsonNode> again = cancel(first);

        assertThat(again.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(again.getBody().get("status").asText()).isEqualTo("CANCELLED");
        assertThat(again.getBody().get("cancelledAt").asText()).isEqualTo(NOW.toInstant().toString());
        assertThat(money(sales(hall).get("totalAmount"))).isEqualByComparingTo("180.00");
        assertThat(book(screeningId, "C1").getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(get("/api/bookings/" + rebooked).getBody().get("status").asText()).isEqualTo("ACTIVE");
    }

    @Test
    void simultaneousCancellationsOfOneBookingRemoveItsSalesOnce() throws Exception {
        String hall = uniqueHall();
        long screeningId = createScreening(hall, EVENING_SHOW, "180.00");
        long target = book(screeningId, "D1", "D2").getBody().get("id").asLong();
        book(screeningId, "D3");

        List<ResponseEntity<JsonNode>> responses = simultaneously(10, i -> cancel(target));

        assertThat(responses).allSatisfy(r -> assertThat(r.getStatusCode()).as(String.valueOf(r.getBody())).isEqualTo(HttpStatus.OK));
        JsonNode after = sales(hall);
        assertThat(after.get("totalSeatsSold").asLong()).isEqualTo(1);
        assertThat(money(after.get("totalAmount"))).isEqualByComparingTo("180.00");
    }

    @Test
    void bookingCannotBeCancelledOnceTheScreeningHasStarted() {
        long screeningId = createScreening("180.00");
        long bookingId = book(screeningId, "E1").getBody().get("id").asLong();
        clock.set(EVENING_SHOW.toInstant());

        ResponseEntity<JsonNode> response = cancel(bookingId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().get("code").asText()).isEqualTo("SCREENING_STARTED");
        assertThat(get("/api/bookings/" + bookingId).getBody().get("status").asText()).isEqualTo("ACTIVE");
    }

    @Test
    void cancelledBookingsAreFoundWithTheCancelledStatusFilter() {
        String hall = uniqueHall();
        long screeningId = createScreening(hall, EVENING_SHOW, "180.00");
        long cancelled = book(screeningId, "A5").getBody().get("id").asLong();
        long active = book(screeningId, "A6").getBody().get("id").asLong();
        cancel(cancelled);

        JsonNode page = get("/api/bookings?hall=" + hall + "&status=CANCELLED").getBody();

        assertThat(page.get("items").findValues("id").stream().map(JsonNode::asLong).toList())
                .containsExactly(cancelled).doesNotContain(active);
    }

    @Test
    void cancellingAnUnknownBookingReturns404() {
        assertThat(cancel(999_999L).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }
}
