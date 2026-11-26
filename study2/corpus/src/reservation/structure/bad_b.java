import java.util.HashMap;
import java.util.Map;

class Registry {
    static Map<String, Object> all = new HashMap<>();

    static boolean store(String room, String guest) {
        if (all.containsKey(room)) {
            Screen.show(room);
            return false;
        }
        all.put(room, guest);
        Screen.show(room);
        return Reservation.confirmed(guest);
    }
}

class Screen {
    static String shown;

    static void show(String room) {
        shown = room;
        Reservation.occupied = Registry.all.size();
    }
}

class Reservation {
    static int occupied;

    static boolean confirmed(String guest) {
        return guest.equals(Registry.all.get(Screen.shown));
    }

    static boolean book(String room, String guest) {
        return Registry.store(room, guest);
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(Reservation.book("101", "Anna") + " " + Reservation.book("101", "Ben"));
    }
}
