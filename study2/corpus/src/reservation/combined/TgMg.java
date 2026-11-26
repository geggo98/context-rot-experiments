import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

record Reservation(String id, RoomNumber room, List<Night> nights, ReservationStatus status) {
    Reservation {
        nights = List.copyOf(nights);
    }

    static Reservation requested(String id, RoomNumber room) {
        return new Reservation(id, room, List.of(), new Requested());
    }

    Reservation withNight(Night night) {
        List<Night> extended = Stream.concat(nights.stream(), Stream.of(night)).toList();
        return new Reservation(id, room, extended, status);
    }

    Reservation confirm() {
        return new Reservation(id, room, nights, new Confirmed());
    }

    Reservation cancel() {
        return new Reservation(id, room, nights, new Cancelled());
    }

    Money total() {
        return nights.stream().map(Night::charge).reduce(new Money(BigDecimal.ZERO), Money::plus);
    }

    boolean isConfirmed() {
        return status instanceof Confirmed;
    }
}

record Money(BigDecimal amount) {
    Money plus(Money other) {
        return new Money(amount.add(other.amount));
    }

    Money times(int factor) {
        return new Money(amount.multiply(BigDecimal.valueOf(factor)));
    }
}

record RoomNumber(String code) {}

sealed interface ReservationStatus permits Requested, Confirmed, Cancelled {}
record Requested() implements ReservationStatus {}
record Confirmed() implements ReservationStatus {}
record Cancelled() implements ReservationStatus {}

record Night(LocalDate date, Money rate, int adults) {
    private static final Money CITY_TAX = new Money(new BigDecimal("2.50"));

    Money charge() {
        return rate.plus(CITY_TAX.times(adults));
    }
}

class FrontDesk {
    static Reservation book(String id, RoomNumber room, List<Night> nights) {
        Reservation reservation = Reservation.requested(id, room);
        for (Night night : nights) {
            reservation = reservation.withNight(night);
        }
        return reservation.confirm();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Night first = new Night(LocalDate.of(2026, 3, 1), new Money(new BigDecimal("89.50")), 2);
        Night second = new Night(LocalDate.of(2026, 3, 2), new Money(new BigDecimal("120.25")), 2);
        Reservation booked = FrontDesk.book("r1", new RoomNumber("101"), List.of(first, second));
        System.out.printf("%.2f %b %d%n", booked.total().amount(), booked.isConfirmed(), booked.nights().size());
    }
}
