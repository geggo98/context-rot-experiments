import java.util.HashMap;
import java.util.Map;

record Reservation(String room, String guest) {}

interface RoomLedger {
    boolean isTaken(String room);

    void hold(Reservation reservation);
}

class InMemoryLedger implements RoomLedger {
    private final Map<String, Reservation> held = new HashMap<>();

    public boolean isTaken(String room) {
        return held.containsKey(room);
    }

    public void hold(Reservation reservation) {
        held.put(reservation.room(), reservation);
    }
}

class BookRoom {
    private final RoomLedger ledger;

    BookRoom(RoomLedger ledger) {
        this.ledger = ledger;
    }

    boolean book(String room, String guest) {
        if (ledger.isTaken(room)) {
            return false;
        }
        ledger.hold(new Reservation(room, guest));
        return true;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        BookRoom desk = new BookRoom(new InMemoryLedger());
        System.out.println(desk.book("101", "Anna") + " " + desk.book("101", "Ben"));
    }
}
