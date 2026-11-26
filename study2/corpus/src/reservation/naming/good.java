import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

record Stay(LocalDate arrival, LocalDate departure) {
    int nights() {
        return (int) ChronoUnit.DAYS.between(arrival, departure);
    }

    boolean overlaps(Stay other) {
        return arrival.isBefore(other.departure) && other.arrival.isBefore(departure);
    }
}

record Room(String roomNumber, BigDecimal nightlyRate) {
    BigDecimal priceFor(Stay stay) {
        return nightlyRate.multiply(BigDecimal.valueOf(stay.nights()));
    }
}

record Reservation(String guest, Room room, Stay stay) {
    BigDecimal price() {
        return room.priceFor(stay);
    }

    boolean conflictsWith(Reservation rival) {
        return room.equals(rival.room) && stay.overlaps(rival.stay);
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Room suite = new Room("101", new BigDecimal("89.50"));
        Reservation mine = new Reservation("Anna", suite, new Stay(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 4)));
        Reservation theirs = new Reservation("Ben", suite, new Stay(LocalDate.of(2026, 3, 3), LocalDate.of(2026, 3, 5)));
        System.out.println(mine.price() + " " + mine.conflictsWith(theirs));
    }
}
