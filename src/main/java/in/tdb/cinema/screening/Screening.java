package in.tdb.cinema.screening;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
public class Screening {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String movieTitle;

    @Column(nullable = false)
    private String hall;

    @Column(nullable = false)
    private Instant startsAt;

    @Column(name = "seat_rows", nullable = false)
    private int rows;

    @Column(nullable = false)
    private int seatsPerRow;

    @Column(nullable = false)
    private BigDecimal ticketPrice;

    @Column(nullable = false)
    private boolean active;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected Screening() {
    }

    public Screening(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public boolean hasSeat(SeatCode seat) {
        return seat.rowIndex() < rows && seat.number() <= seatsPerRow;
    }

    public boolean hasLayout(int rows, int seatsPerRow) {
        return this.rows == rows && this.seatsPerRow == seatsPerRow;
    }

    public boolean hasStartedAt(Instant now) {
        return !startsAt.isAfter(now);
    }

    public void update(String movieTitle, String hall, Instant startsAt, int rows, int seatsPerRow,
                       BigDecimal ticketPrice, boolean active) {
        this.movieTitle = movieTitle;
        this.hall = hall;
        this.startsAt = startsAt;
        this.rows = rows;
        this.seatsPerRow = seatsPerRow;
        this.ticketPrice = ticketPrice;
        this.active = active;
    }

    public Long getId() {
        return id;
    }

    public String getMovieTitle() {
        return movieTitle;
    }

    public String getHall() {
        return hall;
    }

    public Instant getStartsAt() {
        return startsAt;
    }

    public int getRows() {
        return rows;
    }

    public int getSeatsPerRow() {
        return seatsPerRow;
    }

    public BigDecimal getTicketPrice() {
        return ticketPrice;
    }

    public boolean isActive() {
        return active;
    }
}
