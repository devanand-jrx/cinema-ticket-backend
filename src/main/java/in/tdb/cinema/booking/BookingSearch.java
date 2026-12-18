package in.tdb.cinema.booking;

import in.tdb.cinema.screening.Screening;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

public record BookingSearch(String hall, LocalDate date, BookingStatus status, String phone, Long after, int size) {

    Specification<Booking> toSpecification(ZoneId zone) {
        return (root, query, cb) -> {
            Join<Booking, Screening> screening = root.join("screening");
            List<Predicate> where = new ArrayList<>();
            where.add(cb.equal(screening.get("hall"), hall));
            if (date != null) {
                Instant from = date.atStartOfDay(zone).toInstant();
                Instant to = date.plusDays(1).atStartOfDay(zone).toInstant();
                where.add(cb.greaterThanOrEqualTo(screening.get("startsAt"), from));
                where.add(cb.lessThan(screening.get("startsAt"), to));
            }
            if (status != null) {
                where.add(cb.equal(root.get("status"), status));
            }
            if (phone != null) {
                where.add(cb.equal(root.get("phone"), phone));
            }
            if (after != null) {
                where.add(cb.lessThan(root.get("id"), after));
            }
            return cb.and(where.toArray(Predicate[]::new));
        };
    }
}
