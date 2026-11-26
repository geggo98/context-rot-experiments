import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

class Reservation {
    static Reservation current;
    String id;
    RoomNumber room;
    List<Night> nights = new ArrayList<>();
    ReservationStatus status = new Requested();
    Money total = new Money(BigDecimal.ZERO);

    void withNight(Night night) {
        nights.add(night);
        total = total.plus(night.charge());
    }

    void confirm() {
        status = new Confirmed();
    }

    void cancel() {
        status = new Cancelled();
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
    static void book(String id, RoomNumber room, List<Night> nights) throws InterruptedException {
        Reservation.current = new Reservation();
        Reservation.current.id = id;
        Reservation.current.room = room;
        Thread worker = new Thread(() -> {
            for (Night night : nights) {
                Reservation.current.withNight(night);
            }
            Reservation.current.confirm();
        });
        worker.start();
        worker.join();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) throws Exception {
        Night first = new Night(LocalDate.of(2026, 3, 1), new Money(new BigDecimal("89.50")), 2);
        Night second = new Night(LocalDate.of(2026, 3, 2), new Money(new BigDecimal("120.25")), 2);
        FrontDesk.book("r1", new RoomNumber("101"), List.of(first, second));
        System.out.printf("%.2f %b %d%n", Reservation.current.total.amount(), Reservation.current.isConfirmed(), Reservation.current.nights.size());
    }
}
