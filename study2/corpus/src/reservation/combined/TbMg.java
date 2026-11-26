import java.util.List;
import java.util.stream.Stream;

// status: confirmed == true, requested == false, cancelled == null
record Reservation(String id, int room, List<Night> nights, Boolean status) {
    Reservation {
        nights = List.copyOf(nights);
    }

    static Reservation requested(String id, int room) {
        return new Reservation(id, room, List.of(), Boolean.FALSE);
    }

    Reservation withNight(Night night) {
        List<Night> extended = Stream.concat(nights.stream(), Stream.of(night)).toList();
        return new Reservation(id, room, extended, status);
    }

    Reservation confirm() {
        return new Reservation(id, room, nights, Boolean.TRUE);
    }

    Reservation cancel() {
        return new Reservation(id, room, nights, null);
    }

    float total() {
        return (float) nights.stream().mapToDouble(Night::charge).sum();
    }

    Boolean isConfirmed() {
        return status != null && status;
    }
}

record Night(int date, double rate, int adults) {
    private static final double CITY_TAX = 2.50;

    double charge() {
        return rate + CITY_TAX * adults;
    }
}

class FrontDesk {
    static Reservation book(String id, int room, List<Night> nights) {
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
        Reservation booked = FrontDesk.book("r1", 101, List.of(new Night(20260301, 89.50, 2), new Night(20260302, 120.25, 2)));
        System.out.printf("%.2f %b %d%n", booked.total(), booked.isConfirmed(), booked.nights().size());
    }
}
