package in.tdb.cinema.report;

import in.tdb.cinema.booking.BookingSeat;
import in.tdb.cinema.booking.BookingStatus;
import in.tdb.cinema.screening.Screening;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface SalesQueries extends Repository<BookingSeat, Long> {

    @Query("""
            select sc from Screening sc
            where sc.hall = :hall and sc.startsAt >= :from and sc.startsAt < :to
            order by sc.startsAt, sc.id""")
    List<Screening> screeningsStartingBetween(String hall, Instant from, Instant to);

    @Query("""
            select new in.tdb.cinema.report.ScreeningSales(s.screeningId, count(s), sum(s.price))
            from BookingSeat s join s.booking b
            where s.screeningId in :screeningIds and b.status = :status
            group by s.screeningId""")
    List<ScreeningSales> salesByScreening(Collection<Long> screeningIds, BookingStatus status);
}
