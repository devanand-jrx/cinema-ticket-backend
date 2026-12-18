package in.tdb.cinema.support;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntFunction;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(IntegrationTest.ClockConfig.class)
public abstract class IntegrationTest {

    protected static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    protected static final OffsetDateTime NOW = OffsetDateTime.parse("2026-12-18T10:00:00+05:30");
    protected static final OffsetDateTime EVENING_SHOW = OffsetDateTime.parse("2026-12-20T18:30:00+05:30");

    private static final AtomicInteger HALLS = new AtomicInteger();

    @Autowired
    protected TestRestTemplate http;

    @Autowired
    protected MutableClock clock;

    @TestConfiguration
    static class ClockConfig {
        @Bean
        @Primary
        MutableClock testClock() {
            return new MutableClock(NOW.toInstant(), IST);
        }
    }

    @BeforeEach
    void resetClock() {
        clock.set(NOW.toInstant());
    }

    protected ResponseEntity<JsonNode> post(String path, Object body) {
        return http.postForEntity(path, body, JsonNode.class);
    }

    protected ResponseEntity<JsonNode> put(String path, Object body) {
        return http.exchange(path, HttpMethod.PUT, new HttpEntity<>(body), JsonNode.class);
    }

    protected ResponseEntity<JsonNode> get(String path) {
        return http.exchange(path, HttpMethod.GET, null, JsonNode.class);
    }

    protected static String uniqueHall() {
        return "HALL-" + HALLS.incrementAndGet();
    }

    protected static Map<String, Object> screeningBody(String hall, OffsetDateTime startsAt, String price, boolean active) {
        Map<String, Object> body = new HashMap<>();
        body.put("movieTitle", "Manichitrathazhu");
        body.put("hall", hall);
        body.put("startsAt", startsAt.toString());
        body.put("rows", 5);
        body.put("seatsPerRow", 10);
        body.put("ticketPrice", new BigDecimal(price));
        body.put("active", active);
        return body;
    }

    protected long createScreening(String hall, OffsetDateTime startsAt, String price) {
        ResponseEntity<JsonNode> response = post("/api/screenings", screeningBody(hall, startsAt, price, true));
        return response.getBody().get("id").asLong();
    }

    protected long createScreening(String price) {
        return createScreening(uniqueHall(), EVENING_SHOW, price);
    }

    protected static Map<String, Object> bookingBody(String phone, String... seats) {
        return Map.of("customerName", "Anjali", "phone", phone, "seats", List.of(seats));
    }

    protected ResponseEntity<JsonNode> book(long screeningId, String... seats) {
        return post("/api/screenings/" + screeningId + "/bookings", bookingBody("9847012345", seats));
    }

    protected List<ResponseEntity<JsonNode>> simultaneously(int requests, IntFunction<ResponseEntity<JsonNode>> call) throws Exception {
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

    protected static BigDecimal money(JsonNode node) {
        return new BigDecimal(node.asText());
    }
}
