package in.tdb.cinema.screening;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record SeatCode(char row, int number) {

    private static final Pattern FORMAT = Pattern.compile("([A-Z])([1-9][0-9]?)");

    public static Optional<SeatCode> parse(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        Matcher m = FORMAT.matcher(raw.trim().toUpperCase(Locale.ROOT));
        if (!m.matches()) {
            return Optional.empty();
        }
        return Optional.of(new SeatCode(m.group(1).charAt(0), Integer.parseInt(m.group(2))));
    }

    public int rowIndex() {
        return row - 'A';
    }

    @Override
    public String toString() {
        return row + String.valueOf(number);
    }
}
