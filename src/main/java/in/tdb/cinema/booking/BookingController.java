package in.tdb.cinema.booking;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookingController {

    private final BookingService service;

    public BookingController(BookingService service) {
        this.service = service;
    }

    @PostMapping("/api/screenings/{screeningId}/bookings")
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse create(@PathVariable Long screeningId, @Valid @RequestBody CreateBookingRequest request) {
        return service.create(screeningId, request);
    }

    @GetMapping("/api/bookings/{id}")
    public BookingResponse get(@PathVariable Long id) {
        return service.get(id);
    }
}
