import java.util.ArrayList;
import java.util.List;

class Reservation {
    static Reservation current;
    String id;
    int room;
    List<Night> nights = new ArrayList<>();
    // status: confirmed == true, requested == false, cancelled == null
    Boolean status = Boolean.FALSE;
    float total;

    void withNight(Night night) {
        nights.add(night);
        total = total + (float) night.charge();
    }

    void confirm() {
        status = Boolean.TRUE;
    }

    void cancel() {
        status = null;
    }

    Boolean isConfirmed() {
        return status != null && status;
    }
}

class Night {
    static final double CITY_TAX = 2.50;
    int date;
    double rate;
    int adults;

    double charge() {
        return rate + CITY_TAX * adults;
    }
}

class FrontDesk {
    static void book(String id, int room, List<Night> nights) throws InterruptedException {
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
        Night first = new Night();
        first.date = 20260301;
        first.rate = 89.50;
        first.adults = 2;
        Night second = new Night();
        second.date = 20260302;
        second.rate = 120.25;
        second.adults = 2;
        FrontDesk.book("r1", 101, List.of(first, second));
        System.out.printf("%.2f %b %d%n", Reservation.current.total, Reservation.current.isConfirmed(), Reservation.current.nights.size());
    }
}
