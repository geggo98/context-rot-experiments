import java.util.ArrayList;
import java.util.List;

record TimeSlot(int startHour, int endHour) {
    boolean overlaps(⟦s01:type⟧TimeSlot other) {
        return startHour < other.endHour && ⟦s02:cond⟧other.startHour < endHour;
    }
}

record Guest(String guestName, int partySize) {}

enum ReservationStatus { REQUESTED, CONFIRMED, CANCELLED }

class Reservation {
    private final Guest guest;
    private final TimeSlot slot;
    private ReservationStatus status = ReservationStatus.REQUESTED;

    Reservation(Guest guest, TimeSlot slot) {
        this.guest = guest;
        this.slot = slot;
    }

    boolean conflictsWith(TimeSlot requested) {
        return status != ReservationStatus.CANCELLED && slot.⟦s03:call⟧overlaps(requested);
    }

    void confirm() {
        if (status != ReservationStatus.REQUESTED) {
            throw ⟦s04:syntax⟧new IllegalStateException();
        }
        status = ReservationStatus.CONFIRMED;
    }

    void cancel() {
        if (status == ReservationStatus.CANCELLED) {
            throw new IllegalStateException();
        }
        status = ReservationStatus.CANCELLED;
    }

    boolean isConfirmed() {
        return status == ReservationStatus.CONFIRMED;
    }
}

class Room {
    private final int capacity;
    private final List<Reservation> reservations = new ArrayList<>();

    Room(int capacity) {
        this.capacity = capacity;
    }

    boolean isFree(TimeSlot slot) {
        for (Reservation reservation : reservations) {
            if (reservation.⟦s05:call⟧conflictsWith(slot)) {
                return false;
            }
        }
        return ⟦s06:return⟧true;
    }

    ⟦s07:type⟧Reservation reserve(Guest guest⟦s08:syntax⟧, TimeSlot slot) {
        if (guest.⟦s09:call⟧partySize() > ⟦s10:cond⟧capacity) {
            throw new IllegalArgumentException();
        }
        if (!isFree(⟦s11:arg⟧slot)) {
            throw new IllegalStateException();
        }
        Reservation reservation = new Reservation(guest, ⟦s12:arg⟧slot);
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
        Reservation morning = room.reserve(couple, new TimeSlot(10, 12));
        System.out.println(morning.isConfirmed());
        morning.confirm();
        System.out.println(morning.isConfirmed());
        System.out.println(room.isFree(new TimeSlot(11, 13)));
        System.out.println(room.isFree(new TimeSlot(12, 14)));
        boolean conflictRejected = false;
        try {
            room.reserve(couple, new TimeSlot(11, 13));
        } catch (IllegalStateException e) {
            conflictRejected = true;
        }
        System.out.println(conflictRejected);
        boolean crowdRejected = false;
        try {
            room.reserve(crowd, new TimeSlot(20, 22));
        } catch (IllegalArgumentException e) {
            crowdRejected = true;
        }
        System.out.println(crowdRejected);
        room.reserve(couple, new TimeSlot(12, 14));
        System.out.println(room.reservationCount());
        morning.cancel();
        System.out.println(morning.isConfirmed());
        System.out.println(room.isFree(new TimeSlot(10, 12)));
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
