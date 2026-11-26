import java.util.HashMap;
import java.util.Map;

class HotelSystem {
    private final Map<String, String> reservations = new HashMap<>();
    private final Map<String, Integer> payroll = new HashMap<>();
    private final Map<String, Boolean> cleanedRooms = new HashMap<>();
    private int breakfastsOrdered;

    void payHousekeeper(String name, int cents) {
        payroll.put(name, payroll.getOrDefault(name, 0) + cents);
    }

    void markCleaned(String room) {
        cleanedRooms.put(room, true);
    }

    void orderBreakfast(int persons) {
        breakfastsOrdered = breakfastsOrdered + persons;
    }

    boolean book(String room, String guest) {
        if (reservations.containsKey(room)) {
            return false;
        }
        reservations.put(room, guest);
        return true;
    }

    int breakfastCount() {
        return breakfastsOrdered;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        HotelSystem desk = new HotelSystem();
        System.out.println(desk.book("101", "Anna") + " " + desk.book("101", "Ben"));
    }
}
