package in.tdb.cinema.booking;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import in.tdb.cinema.support.IntegrationTest;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.IntFunction;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;

class SeatAllocationTest extends IntegrationTest {

    @Autowired
    JdbcTemplate jdbc;

    private int heldCount(long screeningId, String seat) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM booking_seat WHERE screening_id = ? AND seat_code = ? AND held = TRUE",
                Integer.class, screeningId, seat);
    }

    private List<ResponseEntity<JsonNode>> simultaneously(int requests, IntFunction<ResponseEntity<JsonNode>> call) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(requests);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<ResponseEntity<JsonNode>>> futures = new ArrayList<>();
            for (int i = 0; i < requests; i++) {
                int n = i;
                futures.add(pool.submit(() -> {
                    start.await();
                    return call.apply(n);
                }));
            }
            start.countDown();
            List<ResponseEntity<JsonNode>> responses = new ArrayList<>();
            for (Future<ResponseEntity<JsonNode>> f : futures) {
                responses.add(f.get(30, TimeUnit.SECONDS));
            }
            return responses;
        } finally {
            pool.shutdownNow();
        }
    }

    private static long count(List<ResponseEntity<JsonNode>> responses, HttpStatus status) {
        return responses.stream().filter(r -> r.getStatusCode() == status).count();
    }

    @Test
    void ifA1IsBookedARequestForA1AndA2FailsAndA2RemainsFree() {
        long screeningId = createScreening("180.00");
        book(screeningId, "A1");

        ResponseEntity<JsonNode> response = book(screeningId, "A1", "A2");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().get("code").asText()).isEqualTo("SEAT_UNAVAILABLE");
        assertThat(response.getBody().get("message").asText()).contains("A1").doesNotContain("A2");
        assertThat(heldCount(screeningId, "A2")).isZero();
        assertThat(book(screeningId, "A2").getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void twentySimultaneousRequestsForSeatB4ExactlyOneSucceeds() throws Exception {
        long screeningId = createScreening("180.00");

        List<ResponseEntity<JsonNode>> responses = simultaneously(20, i ->
                post("/api/screenings/" + screeningId + "/bookings", bookingBody("9100000" + String.format("%03d", i), "B4")));

        assertThat(responses).allSatisfy(r -> assertThat(r.getStatusCode()).as(String.valueOf(r.getBody()))
                .isIn(HttpStatus.CREATED, HttpStatus.CONFLICT));
        assertThat(count(responses, HttpStatus.CREATED)).isEqualTo(1);
        assertThat(count(responses, HttpStatus.CONFLICT)).isEqualTo(19);
        assertThat(responses).filteredOn(r -> r.getStatusCode() == HttpStatus.CONFLICT)
                .allSatisfy(r -> assertThat(r.getBody().get("code").asText()).isEqualTo("SEAT_UNAVAILABLE"));
        assertThat(heldCount(screeningId, "B4")).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM booking WHERE screening_id = ?", Integer.class, screeningId)).isEqualTo(1);
    }

    @Test
    void overlappingMultiSeatBookingsNeverHoldASeatTwiceOrPartially() throws Exception {
        long screeningId = createScreening("180.00");

        List<ResponseEntity<JsonNode>> responses = simultaneously(10, i -> i % 2 == 0
                ? book(screeningId, "C1", "C2")
                : book(screeningId, "C3", "C2"));

        assertThat(responses).allSatisfy(r -> assertThat(r.getStatusCode()).as(String.valueOf(r.getBody()))
                .isIn(HttpStatus.CREATED, HttpStatus.CONFLICT));
        assertThat(count(responses, HttpStatus.CREATED)).isEqualTo(1);
        assertThat(heldCount(screeningId, "C2")).isEqualTo(1);
        assertThat(heldCount(screeningId, "C1") + heldCount(screeningId, "C3")).isEqualTo(1);
    }

    @Test
    void sameSeatInAnotherScreeningIsIndependent() {
        long first = createScreening("180.00");
        long second = createScreening("180.00");
        book(first, "D5");

        assertThat(book(second, "D5").getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }
}
