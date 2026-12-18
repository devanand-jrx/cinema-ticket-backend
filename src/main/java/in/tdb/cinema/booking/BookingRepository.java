package in.tdb.cinema.booking;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface BookingRepository extends JpaRepository<Booking, Long>, JpaSpecificationExecutor<Booking> {

    @EntityGraph(attributePaths = {"seats", "screening"})
    Optional<Booking> findDetailedById(Long id);

    @Query("""
            select s.seatCode from BookingSeat s
            where s.screeningId = :screeningId and s.held = true and s.seatCode in :seats
            order by s.seatCode""")
    List<String> findHeldSeats(Long screeningId, Collection<String> seats);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Booking b set b.status = :cancelled, b.cancelledAt = :now
            where b.id = :id and b.status = :active""")
    int cancelIfActive(Long id, Instant now, BookingStatus active, BookingStatus cancelled);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update BookingSeat s set s.held = null where s.booking.id = :bookingId and s.held = true")
    int releaseSeats(Long bookingId);
}
