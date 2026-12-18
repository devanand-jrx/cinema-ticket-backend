package in.tdb.cinema.screening;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record ScreeningRequest(
        @NotBlank @Size(max = 200) String movieTitle,
        @NotBlank @Size(max = 50) String hall,
        @NotNull OffsetDateTime startsAt,
        @NotNull @Min(1) @Max(26) Integer rows,
        @NotNull @Min(1) @Max(50) Integer seatsPerRow,
        @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal ticketPrice,
        @NotNull Boolean active) {
}
