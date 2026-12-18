package in.tdb.cinema.screening;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ScreeningRepository extends JpaRepository<Screening, Long> {

    @Query("select count(b) > 0 from Booking b where b.screening.id = :screeningId")
    boolean hasBookings(Long screeningId);
}
