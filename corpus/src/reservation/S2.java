import java.util.ArrayList;
import java.util.List;

class HotelManager {
    private final int capacity;
    private final List<String> guestNames = new ArrayList<>();
    private final List<Integer> partySizes = new ArrayList<>();
    private final List<Integer> reservationGuests = new ArrayList<>();
    private final List<Integer> startHours = new ArrayList<>();
    private final List<Integer> endHours = new ArrayList<>();
    private final List<Integer> statuses = new ArrayList<>();
    private int cleaningRuns = 0;

    HotelManager(int capacity) {
        this.capacity = capacity;
    }

    int addGuest(String guestName, int partySize) {
        guestNames.add(guestName);
        partySizes.add(partySize);
        return guestNames.size() - 1;
    }

    boolean overlaps(int reservation, ⟦s01:type⟧int otherStart, int otherEnd) {
        return startHours.get(reservation) < otherEnd && ⟦s02:cond⟧otherStart < endHours.get(reservation);
    }

    boolean conflictsWith(int reservation, int requestedStart, int requestedEnd) {
        return statuses.get(reservation) != 2 && ⟦s03:call⟧overlaps(reservation, requestedStart, requestedEnd);
    }

    void scheduleCleaning() {
        cleaningRuns++;
    }

    void confirm(int reservation) {
        if (statuses.get(reservation) != 0) {
            throw ⟦s04:syntax⟧new IllegalStateException();
        }
        statuses.set(reservation, 1);
    }

    void cancel(int reservation) {
        if (statuses.get(reservation) == 2) {
            throw new IllegalStateException();
        }
        statuses.set(reservation, 2);
        scheduleCleaning();
    }

    boolean isConfirmed(int reservation) {
        return statuses.get(reservation) == 1;
    }

    boolean isFree(int startHour, int endHour) {
        for (int i = 0; i < statuses.size(); i++) {
            if (⟦s05:call⟧conflictsWith(i, startHour, endHour)) {
                return false;
            }
        }
        return ⟦s06:return⟧true;
    }

    int exportCleaningRuns() {
        return cleaningRuns;
    }

    ⟦s07:type⟧int reserve(int guest⟦s08:syntax⟧, int startHour, int endHour) {
        if (partySizes.⟦s09:call⟧get(guest) > ⟦s10:cond⟧capacity) {
            throw new IllegalArgumentException();
        }
        if (!isFree(⟦s11:arg⟧startHour, endHour)) {
            throw new IllegalStateException();
        }
        reservationGuests.add(guest);
        startHours.add(⟦s12:arg⟧startHour);
        endHours.add(endHour);
        statuses.add(0);
        return statuses.size() - 1;
    }

    int reservationCount() {
        return statuses.size();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        HotelManager hotel = new HotelManager(4);
        int couple = hotel.addGuest("G", 2);
        int crowd = hotel.addGuest("H", 9);
        int morning = hotel.reserve(couple, 10, 12);
        System.out.println(hotel.isConfirmed(morning));
        hotel.confirm(morning);
        System.out.println(hotel.isConfirmed(morning));
        System.out.println(hotel.isFree(11, 13));
        System.out.println(hotel.isFree(12, 14));
        boolean conflictRejected = false;
        try {
            hotel.reserve(couple, 11, 13);
        } catch (IllegalStateException e) {
            conflictRejected = true;
        }
        System.out.println(conflictRejected);
        boolean crowdRejected = false;
        try {
            hotel.reserve(crowd, 20, 22);
        } catch (IllegalArgumentException e) {
            crowdRejected = true;
        }
        System.out.println(crowdRejected);
        hotel.reserve(couple, 12, 14);
        System.out.println(hotel.reservationCount());
        hotel.cancel(morning);
        System.out.println(hotel.isConfirmed(morning));
        System.out.println(hotel.isFree(10, 12));
        boolean confirmRejected = false;
        try {
            hotel.confirm(morning);
        } catch (IllegalStateException e) {
            confirmRejected = true;
        }
        System.out.println(confirmRejected);
        boolean cancelRejected = false;
        try {
            hotel.cancel(morning);
        } catch (IllegalStateException e) {
            cancelRejected = true;
        }
        System.out.println(cancelRejected);
    }
}
