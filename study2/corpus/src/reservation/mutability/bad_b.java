import java.util.ArrayList;
import java.util.List;

class Guest {
    String name;
    int age;
}

class Reservation {
    static Reservation active = new Reservation();
    String room = "101";
    int nights = 2;
    int taxable;
    List<Guest> guests = new ArrayList<>();

    void recalculate() {
        taxable = 0;
        for (Guest guest : guests) {
            taxable += guest.age >= 18 ? nights : 0;
        }
    }
}

class FrontDesk {
    static void checkIn() throws InterruptedException {
        Thread porter = new Thread(() -> {
            Guest arriving = new Guest();
            arriving.name = "Anna";
            arriving.age = 34;
            Reservation.active.guests.add(arriving);
            arriving = new Guest();
            arriving.name = "Mia";
            arriving.age = 7;
            Reservation.active.guests.add(arriving);
            Reservation.active.nights += 1;
            Reservation.active.recalculate();
        });
        porter.start();
        porter.join();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) throws Exception {
        FrontDesk.checkIn();
        System.out.println(Reservation.active.taxable);
    }
}
