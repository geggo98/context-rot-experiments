import java.util.ArrayList;
import java.util.List;

record TimeSlot(int startHour, int endHour) {
    // True when the two slots share at least part of their time.
    boolean overlaps(TimeSlot other) {
        return startHour < other.endHour && other.startHour < endHour;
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

    // A cancelled reservation never conflicts.
    boolean conflictsWith(TimeSlot requested) {
        return status != ReservationStatus.CANCELLED && slot.overlaps(requested);
    }

    // Only a requested reservation can be confirmed.
    void confirm() {
        if (status != ReservationStatus.REQUESTED) {
            throw new IllegalStateException();
        }
        status = ReservationStatus.CONFIRMED;
    }

    // Cancelling twice is rejected.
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

    // True when no reservation conflicts with the slot.
    boolean isFree(TimeSlot slot) {
        for (Reservation reservation : reservations) {
            if (reservation.conflictsWith(slot)) {
                return false;
            }
        }
        return true;
    }

    // Rejects a party larger than the room and any conflicting slot.
    Reservation reserve(Guest guest, TimeSlot slot) {
        if (guest.partySize() > capacity) {
            throw new IllegalArgumentException();
        }
        if (!isFree(slot)) {
            throw new IllegalStateException();
        }
        Reservation reservation = new Reservation(guest, slot);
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
