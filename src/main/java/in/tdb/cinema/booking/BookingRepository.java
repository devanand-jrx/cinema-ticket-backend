package in.tdb.cinema.booking;

import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    @EntityGraph(attributePaths = {"seats", "screening"})
    Optional<Booking> findDetailedById(Long id);
}
