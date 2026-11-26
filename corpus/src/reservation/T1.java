import java.util.ArrayList;
import java.util.List;

record Guest(String guestName, int partySize) {}

class Reservation {
    private final Guest guest;
    private final int startHour;
    private final int endHour;
    private String status = "REQUESTED";

    Reservation(Guest guest, int startHour, int endHour) {
        this.guest = guest;
        this.startHour = startHour;
        this.endHour = endHour;
    }

    private boolean overlaps(⟦s01:type⟧int otherStart, int otherEnd) {
        return startHour < otherEnd && ⟦s02:cond⟧otherStart < endHour;
    }

    boolean conflictsWith(int requestedStart, int requestedEnd) {
        return !status.equals("CANCELLED") && ⟦s03:call⟧overlaps(requestedStart, requestedEnd);
    }

    void confirm() {
        if (!status.equals("REQUESTED")) {
            throw ⟦s04:syntax⟧new IllegalStateException();
        }
        status = "CONFIRMED";
    }

    void cancel() {
        if (status.equals("CANCELLED")) {
            throw new IllegalStateException();
        }
        status = "CANCELLED";
    }

    boolean isConfirmed() {
        return status.equals("CONFIRMED");
    }
}

class Room {
    private final int capacity;
    private final List<Reservation> reservations = new ArrayList<>();

    Room(int capacity) {
        this.capacity = capacity;
    }

    boolean isFree(int startHour, int endHour) {
        for (Reservation reservation : reservations) {
            if (reservation.⟦s05:call⟧conflictsWith(startHour, endHour)) {
                return false;
            }
        }
        return ⟦s06:return⟧true;
    }

    ⟦s07:type⟧Reservation reserve(Guest guest⟦s08:syntax⟧, int startHour, int endHour) {
        if (guest.⟦s09:call⟧partySize() > ⟦s10:cond⟧capacity) {
            throw new IllegalArgumentException();
        }
        if (!isFree(⟦s11:arg⟧startHour, endHour)) {
            throw new IllegalStateException();
        }
        Reservation reservation = new Reservation(guest, ⟦s12:arg⟧startHour, endHour);
        reservations.add(reservation);
        return reservation;
    }

    int reservationCount() {
        return reservations.size();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Room room = new Room(4);
        Guest couple = new Guest("G", 2);
        Guest crowd = new Guest("H", 9);
        Reservation morning = room.reserve(couple, 10, 12);
        System.out.println(morning.isConfirmed());
        morning.confirm();
        System.out.println(morning.isConfirmed());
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
        morning.cancel();
        System.out.println(morning.isConfirmed());
        System.out.println(room.isFree(10, 12));
        boolean confirmRejected = false;
        try {
            morning.confirm();
        } catch (IllegalStateException e) {
            confirmRejected = true;
        }
        System.out.println(confirmRejected);
        boolean cancelRejected = false;
        try {
            morning.cancel();
        } catch (IllegalStateException e) {
            cancelRejected = true;
        }
        System.out.println(cancelRejected);
    }
}
