import java.util.ArrayList;
import java.util.List;

class Guest {
    String name;
    int age;

    void setName(String newName) {
        name = newName;
    }

    void setAge(int newAge) {
        age = newAge;
    }

    boolean isAdult() {
        return age >= 18;
    }
}

class Reservation {
    String room;
    int nights;
    List<Guest> guests = new ArrayList<>();

    void setNights(int newNights) {
        nights = newNights;
    }

    int taxableNights() {
        return (int) guests.stream().filter(Guest::isAdult).count() * nights;
    }
}

class FrontDesk {
    static void checkIn(Reservation reservation) {
        Guest adult = new Guest();
        adult.setName("Anna");
        adult.setAge(34);
        reservation.guests.add(adult);
        Guest child = new Guest();
        child.setName("Mia");
        child.setAge(7);
        reservation.guests.add(child);
        reservation.setNights(reservation.nights + 1);
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Reservation reservation = new Reservation();
        reservation.room = "101";
        reservation.setNights(2);
        FrontDesk.checkIn(reservation);
        System.out.println(reservation.taxableNights());
    }
}
