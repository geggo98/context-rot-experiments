import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

class Room {
    private final Map<String, Object> state = new HashMap<>();

    Room(Object capacity) {
        state.put("capacity", capacity);
        state.put("reservations", new ArrayList<Map<String, Object>>());
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> reservations() {
        return (List<Map<String, Object>>) state.get("reservations");
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> asMap(Object value) {
        return (Map<String, Object>) value;
    }

    private Object overlaps(Map<String, Object> reservation, ⟦s01:type⟧Object otherStart, Object otherEnd) {
        return (Integer) reservation.get("startHour") < (Integer) otherEnd
                && (Integer) ⟦s02:cond⟧otherStart < (Integer) reservation.get("endHour");
    }

    private Object conflictsWith(Map<String, Object> reservation, Object requestedStart, Object requestedEnd) {
        return !reservation.get("status").equals("CANCELLED")
                && (Boolean) ⟦s03:call⟧overlaps(reservation, requestedStart, requestedEnd);
    }

    void confirm(Object entry) {
        Map<String, Object> reservation = asMap(entry);
        if (!reservation.get("status").equals("REQUESTED")) {
            throw ⟦s04:syntax⟧new IllegalStateException();
        }
        reservation.put("status", "CONFIRMED");
    }

    void cancel(Object entry) {
        Map<String, Object> reservation = asMap(entry);
        if (reservation.get("status").equals("CANCELLED")) {
            throw new IllegalStateException();
        }
        reservation.put("status", "CANCELLED");
    }

    Object isConfirmed(Object entry) {
        return asMap(entry).get("status").equals("CONFIRMED");
    }

    Object isFree(Object startHour, Object endHour) {
        for (Map<String, Object> reservation : reservations()) {
            if ((Boolean) ⟦s05:call⟧conflictsWith(reservation, startHour, endHour)) {
                return false;
            }
        }
        return ⟦s06:return⟧true;
    }

    ⟦s07:type⟧Object reserve(Object guest⟦s08:syntax⟧, Object startHour, Object endHour) {
        if ((Integer) asMap(guest).⟦s09:call⟧get("partySize") > (Integer) ⟦s10:cond⟧state.get("capacity")) {
            throw new IllegalArgumentException();
        }
        if (!(Boolean) isFree(⟦s11:arg⟧startHour, endHour)) {
            throw new IllegalStateException();
        }
        Map<String, Object> reservation = new HashMap<>();
        reservation.put("guest", guest);
        reservation.put("startHour", ⟦s12:arg⟧startHour);
        reservation.put("endHour", endHour);
        reservation.put("status", "REQUESTED");
        reservations().add(reservation);
        return reservation;
    }

    Object reservationCount() {
        return reservations().size();
    }
}
//---HARNESS---
class Harness {
    static Map<String, Object> guest(String guestName, int partySize) {
        Map<String, Object> guest = new HashMap<>();
        guest.put("guestName", guestName);
        guest.put("partySize", partySize);
        return guest;
    }

    public static void main(String[] args) {
        Room room = new Room(4);
        Object couple = guest("G", 2);
        Object crowd = guest("H", 9);
        Object morning = room.reserve(couple, 10, 12);
        System.out.println(room.isConfirmed(morning));
        room.confirm(morning);
        System.out.println(room.isConfirmed(morning));
        System.out.println(room.isFree(11, 13));
        System.out.println(room.isFree(12, 14));
        boolean conflictRejected = false;
        try {
            room.reserve(couple, 11, 13);
        } catch (IllegalStateException e) {
            conflictRejected = true;
        }
        System.out.println(conflictRejected);
        boolean crowdRejected = false;
        try {
            room.reserve(crowd, 20, 22);
        } catch (IllegalArgumentException e) {
            crowdRejected = true;
        }
        System.out.println(crowdRejected);
        room.reserve(couple, 12, 14);
        System.out.println(room.reservationCount());
        room.cancel(morning);
        System.out.println(room.isConfirmed(morning));
        System.out.println(room.isFree(10, 12));
        boolean confirmRejected = false;
        try {
            room.confirm(morning);
        } catch (IllegalStateException e) {
            confirmRejected = true;
        }
        System.out.println(confirmRejected);
        boolean cancelRejected = false;
        try {
            room.cancel(morning);
        } catch (IllegalStateException e) {
            cancelRejected = true;
        }
        System.out.println(cancelRejected);
    }
}
