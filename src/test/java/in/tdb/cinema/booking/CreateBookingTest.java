package in.tdb.cinema.booking;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import in.tdb.cinema.support.IntegrationTest;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class CreateBookingTest extends IntegrationTest {

    @Test
    void threeSeatsAt180EachTotal540() {
        long screeningId = createScreening("180.00");

        ResponseEntity<JsonNode> created = book(screeningId, "A1", "A2", "A3");

        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(money(created.getBody().get("totalAmount"))).isEqualByComparingTo("540.00");

        JsonNode fetched = get("/api/bookings/" + created.getBody().get("id").asLong()).getBody();
        assertThat(fetched.get("status").asText()).isEqualTo("ACTIVE");
        assertThat(fetched.get("startsAt").asText()).isEqualTo("2026-12-20T18:30:00+05:30");
        assertThat(money(fetched.get("totalAmount"))).isEqualByComparingTo("540.00");
        assertThat(fetched.get("seats")).hasSize(3);
        assertThat(fetched.get("seats").findValuesAsText("seat")).containsExactly("A1", "A2", "A3");
        assertThat(fetched.get("seats").findValues("price")).allSatisfy(p -> assertThat(money(p)).isEqualByComparingTo("180.00"));
    }

    @Test
    void seatOutsideTheScreeningLayoutIsRejected() {
        long screeningId = createScreening("180.00");

        ResponseEntity<JsonNode> rowOutside = book(screeningId, "A1", "F1");
        ResponseEntity<JsonNode> numberOutside = book(screeningId, "A11");

        assertThat(rowOutside.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(rowOutside.getBody().get("code").asText()).isEqualTo("SEAT_OUTSIDE_LAYOUT");
        assertThat(rowOutside.getBody().get("message").asText()).contains("F1").doesNotContain("A1");
        assertThat(numberOutside.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
    }

    @Test
    void lastSeatOfTheLayoutCanBeBooked() {
        long screeningId = createScreening("180.00");

        assertThat(book(screeningId, "E10").getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void priceChangeAfterBookingDoesNotChangeTheBookingTotal() {
        String hall = uniqueHall();
        long screeningId = createScreening(hall, EVENING_SHOW, "180.00");
        long bookingId = book(screeningId, "B1", "B2").getBody().get("id").asLong();

        put("/api/screenings/" + screeningId, screeningBody(hall, EVENING_SHOW, "250.00", true));

        assertThat(money(get("/api/bookings/" + bookingId).getBody().get("totalAmount"))).isEqualByComparingTo("360.00");
        assertThat(money(book(screeningId, "C1").getBody().get("totalAmount"))).isEqualByComparingTo("250.00");
    }

    @Test
    void duplicateSeatIdsAreRejectedIgnoringCase() {
        long screeningId = createScreening("180.00");

        ResponseEntity<JsonNode> response = book(screeningId, "A1", "a1");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().get("code").asText()).isEqualTo("DUPLICATE_SEAT");
    }

    @Test
    void malformedSeatIdIsRejected() {
        long screeningId = createScreening("180.00");

        ResponseEntity<JsonNode> response = book(screeningId, "1A");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().get("code").asText()).isEqualTo("INVALID_SEAT");
    }

    @Test
    void inactiveScreeningCannotBeBooked() {
        long screeningId = post("/api/screenings", screeningBody(uniqueHall(), EVENING_SHOW, "180.00", false))
                .getBody().get("id").asLong();

        ResponseEntity<JsonNode> response = book(screeningId, "A1");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().get("code").asText()).isEqualTo("SCREENING_INACTIVE");
    }

    @Test
    void screeningThatHasStartedCannotBeBooked() {
        long screeningId = createScreening("180.00");
        clock.set(EVENING_SHOW.toInstant());

        ResponseEntity<JsonNode> response = book(screeningId, "A1");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().get("code").asText()).isEqualTo("SCREENING_STARTED");
    }

    @Test
    void invalidCustomerFieldsReturnFieldErrorsInTheCommonFormat() {
        long screeningId = createScreening("180.00");

        ResponseEntity<JsonNode> response = post("/api/screenings/" + screeningId + "/bookings",
                Map.of("customerName", " ", "phone", "12345", "seats", List.of()));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().get("code").asText()).isEqualTo("VALIDATION_FAILED");
        assertThat(response.getBody().get("fieldErrors").findValuesAsText("field"))
                .containsExactlyInAnyOrder("customerName", "phone", "seats");
    }

    @Test
    void unknownScreeningAndBookingReturn404() {
        assertThat(book(999_999L, "A1").getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(get("/api/bookings/999999").getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }
}
