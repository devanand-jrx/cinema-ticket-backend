package in.tdb.cinema.booking;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

public record CreateBookingRequest(
        @NotBlank @Size(max = 100) String customerName,
        @NotNull @Pattern(regexp = "[6-9][0-9]{9}", message = "must be a 10-digit Indian mobile number") String phone,
        @NotNull @Size(min = 1, max = 10) List<@NotBlank String> seats) {
}
