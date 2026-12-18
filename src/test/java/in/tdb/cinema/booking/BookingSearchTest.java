package in.tdb.cinema.booking;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import in.tdb.cinema.support.IntegrationTest;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;

class BookingSearchTest extends IntegrationTest {

    @Autowired
    JdbcTemplate jdbc;

    private long bookAs(long screeningId, String phone, String seat) {
        return post("/api/screenings/" + screeningId + "/bookings", bookingBody(phone, seat)).getBody().get("id").asLong();
    }

    private static List<Long> ids(JsonNode page) {
        return page.get("items").findValues("id").stream().map(JsonNode::asLong).toList();
    }

    @Test
    void searchingForAPhoneNumberReturnsOnlyBookingsForThatNumber() {
        String hall = uniqueHall();
        long screeningId = createScreening(hall, EVENING_SHOW, "180.00");
        long first = bookAs(screeningId, "9000000001", "A1");
        bookAs(screeningId, "9000000002", "A2");
        long second = bookAs(screeningId, "9000000001", "A3");

        JsonNode page = get("/api/bookings?hall=" + hall + "&phone=9000000001").getBody();

        assertThat(ids(page)).containsExactly(second, first);
        assertThat(page.get("items").findValuesAsText("phone")).containsOnly("9000000001");
        assertThat(page.get("nextCursor").isNull()).isTrue();
    }

    @Test
    void consecutivePagesContainAllMatchesWithoutDuplicatesOrOmissions() {
        String hall = uniqueHall();
        long screeningId = createScreening(hall, EVENING_SHOW, "180.00");
        List<Long> created = new ArrayList<>();
        for (int i = 1; i <= 7; i++) {
            created.add(bookAs(screeningId, "9000000003", "B" + i));
        }

        List<Long> seen = new ArrayList<>();
        String cursor = "";
        int pages = 0;
        do {
            JsonNode page = get("/api/bookings?hall=" + hall + "&size=3" + cursor).getBody();
            seen.addAll(ids(page));
            pages++;
            cursor = page.get("nextCursor").isNull() ? null : "&after=" + page.get("nextCursor").asLong();
        } while (cursor != null);

        assertThat(pages).isEqualTo(3);
        assertThat(seen).doesNotHaveDuplicates().containsExactlyElementsOf(created.reversed());
    }

    @Test
    void screeningDateIsTheIndianCalendarDate() {
        String hall = uniqueHall();
        long justAfterMidnight = createScreening(hall, OffsetDateTime.parse("2026-12-21T00:15:00+05:30"), "180.00");
        long lateEvening = createScreening(hall, OffsetDateTime.parse("2026-12-20T23:50:00+05:30"), "180.00");
        long onTwentyFirst = bookAs(justAfterMidnight, "9000000004", "A1");
        long onTwentieth = bookAs(lateEvening, "9000000004", "A1");

        assertThat(ids(get("/api/bookings?hall=" + hall + "&date=2026-12-21").getBody())).containsExactly(onTwentyFirst);
        assertThat(ids(get("/api/bookings?hall=" + hall + "&date=2026-12-20").getBody())).containsExactly(onTwentieth);
    }

    @Test
    void otherHallsBookingsAreNotReturned() {
        String hall = uniqueHall();
        long mine = bookAs(createScreening(hall, EVENING_SHOW, "180.00"), "9000000005", "A1");
        bookAs(createScreening(uniqueHall(), EVENING_SHOW, "180.00"), "9000000005", "A1");

        assertThat(ids(get("/api/bookings?hall=" + hall + "&status=ACTIVE").getBody())).containsExactly(mine);
    }

    @Test
    void invalidSearchParametersAreRejected() {
        String hall = uniqueHall();
        ResponseEntity<JsonNode> noHall = get("/api/bookings?phone=9000000006");
        ResponseEntity<JsonNode> badPhone = get("/api/bookings?hall=" + hall + "&phone=12345");
        ResponseEntity<JsonNode> badStatus = get("/api/bookings?hall=" + hall + "&status=REFUNDED");
        ResponseEntity<JsonNode> badDate = get("/api/bookings?hall=" + hall + "&date=21-12-2026");
        ResponseEntity<JsonNode> tooBig = get("/api/bookings?hall=" + hall + "&size=101");

        assertThat(List.of(noHall, badPhone, badStatus, badDate, tooBig))
                .allSatisfy(r -> assertThat(r.getStatusCode()).as(String.valueOf(r.getBody())).isEqualTo(HttpStatus.BAD_REQUEST));
        assertThat(badPhone.getBody().get("fieldErrors").findValuesAsText("field")).containsExactly("phone");
    }

    @Test
    void blankOptionalFiltersAreIgnoredLikeMissingOnes() {
        String hall = uniqueHall();
        long id = bookAs(createScreening(hall, EVENING_SHOW, "180.00"), "9000000008", "A1");

        ResponseEntity<JsonNode> response = get("/api/bookings?hall=" + hall + "&phone=&date=&status=");

        assertThat(response.getStatusCode()).as(String.valueOf(response.getBody())).isEqualTo(HttpStatus.OK);
        assertThat(ids(response.getBody())).containsExactly(id);
    }

    @Test
    void emptyResultIsAnEmptyPage() {
        JsonNode page = get("/api/bookings?hall=" + uniqueHall()).getBody();

        assertThat(page.get("items")).isEmpty();
        assertThat(page.get("nextCursor").isNull()).isTrue();
    }

    @Test
    void hallDateAndHallPhoneSearchesUseIndexesInsteadOfTableScans() {
        String byDate = jdbc.queryForObject("""
                EXPLAIN SELECT b.id FROM booking b JOIN screening s ON s.id = b.screening_id
                WHERE s.hall = 'HALL-X' AND s.starts_at >= TIMESTAMP WITH TIME ZONE '2026-12-20 18:30:00+00'
                AND s.starts_at < TIMESTAMP WITH TIME ZONE '2026-12-21 18:30:00+00'
                ORDER BY b.id DESC LIMIT 21""", String.class);
        String byPhone = jdbc.queryForObject("""
                EXPLAIN SELECT b.id FROM booking b JOIN screening s ON s.id = b.screening_id
                WHERE s.hall = 'HALL-X' AND b.phone = '9000000007' ORDER BY b.id DESC LIMIT 21""", String.class);

        assertThat(byDate).containsIgnoringCase("idx_screening_hall_starts").doesNotContainIgnoringCase("tableScan");
        assertThat(byPhone).doesNotContainIgnoringCase("tableScan");
    }
}
