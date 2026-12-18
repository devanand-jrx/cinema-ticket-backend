package in.tdb.cinema.booking;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.math.BigDecimal;

@Entity
public class BookingSeat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id")
    private Booking booking;

    @Column(nullable = false)
    private String seatCode;

    @Column(nullable = false)
    private BigDecimal price;

    protected BookingSeat() {
    }

    BookingSeat(Booking booking, String seatCode, BigDecimal price) {
        this.booking = booking;
        this.seatCode = seatCode;
        this.price = price;
    }

    public String getSeatCode() {
        return seatCode;
    }

    public BigDecimal getPrice() {
        return price;
    }
}
