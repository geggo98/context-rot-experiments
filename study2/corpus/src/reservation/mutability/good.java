import java.util.List;
import java.util.stream.Stream;

record Guest(String name, int age) {
    boolean isAdult() {
        return age >= 18;
    }
}

record Reservation(String room, List<Guest> guests, int nights) {
    Reservation {
        guests = List.copyOf(guests);
    }

    Reservation withGuest(Guest guest) {
        return new Reservation(room, Stream.concat(guests.stream(), Stream.of(guest)).toList(), nights);
    }

    Reservation extendedBy(int extraNights) {
        return new Reservation(room, guests, nights + extraNights);
    }

    int taxableNights() {
        return (int) guests.stream().filter(Guest::isAdult).count() * nights;
    }
}

class FrontDesk {
    static Reservation checkIn(Reservation reservation) {
        return reservation.withGuest(new Guest("Anna", 34)).withGuest(new Guest("Mia", 7)).extendedBy(1);
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(FrontDesk.checkIn(new Reservation("101", List.of(), 2)).taxableNights());
    }
}
