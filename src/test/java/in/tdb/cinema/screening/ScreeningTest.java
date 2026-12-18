package in.tdb.cinema.screening;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import in.tdb.cinema.support.IntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class ScreeningTest extends IntegrationTest {

    @Test
    void createdScreeningIsReturnedWithItsLayoutAndPrice() {
        String hall = uniqueHall();

        ResponseEntity<JsonNode> created = post("/api/screenings", screeningBody(hall, EVENING_SHOW, "180.50", true));

        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        JsonNode fetched = get("/api/screenings/" + created.getBody().get("id").asLong()).getBody();
        assertThat(fetched.get("hall").asText()).isEqualTo(hall);
        assertThat(fetched.get("rows").asInt()).isEqualTo(5);
        assertThat(fetched.get("seatsPerRow").asInt()).isEqualTo(10);
        assertThat(money(fetched.get("ticketPrice"))).isEqualByComparingTo("180.50");
        assertThat(fetched.get("startsAt").asText()).isEqualTo("2026-12-20T18:30:00+05:30");
    }

    @Test
    void priceWithMoreThanTwoDecimalsIsRejected() {
        ResponseEntity<JsonNode> response = post("/api/screenings", screeningBody(uniqueHall(), EVENING_SHOW, "180.005", true));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().get("fieldErrors").findValuesAsText("field")).containsExactly("ticketPrice");
    }

    @Test
    void screeningStartingInThePastIsRejected() {
        ResponseEntity<JsonNode> response = post("/api/screenings", screeningBody(uniqueHall(), NOW.minusMinutes(1), "180.00", true));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().get("code").asText()).isEqualTo("START_IN_PAST");
    }

    @Test
    void layoutCannotChangeOnceTheScreeningHasBookings() {
        String hall = uniqueHall();
        long id = createScreening(hall, EVENING_SHOW, "180.00");
        book(id, "E10");
        Map<String, Object> smaller = screeningBody(hall, EVENING_SHOW, "180.00", true);
        smaller.put("rows", 4);

        ResponseEntity<JsonNode> response = put("/api/screenings/" + id, smaller);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().get("code").asText()).isEqualTo("LAYOUT_LOCKED");
        assertThat(get("/api/screenings/" + id).getBody().get("rows").asInt()).isEqualTo(5);
    }

    @Test
    void screeningCanBeDeactivated() {
        String hall = uniqueHall();
        long id = createScreening(hall, EVENING_SHOW, "180.00");

        ResponseEntity<JsonNode> response = put("/api/screenings/" + id, screeningBody(hall, EVENING_SHOW, "180.00", false));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().get("active").asBoolean()).isFalse();
    }
}
