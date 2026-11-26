import java.util.ArrayList;
import java.util.List;

class GuestDto {
    private String guestName;
    private int partySize;

    public String getGuestName() {
        return guestName;
    }

    public void setGuestName(String guestName) {
        this.guestName = guestName;
    }

    public int getPartySize() {
        return partySize;
    }

    public void setPartySize(int partySize) {
        this.partySize = partySize;
    }
}

class ReservationDto {
    private GuestDto guest;
    private int startHour;
    private int endHour;
    private String status = "REQUESTED";

    public GuestDto getGuest() {
        return guest;
    }

    public void setGuest(GuestDto guest) {
        this.guest = guest;
    }

    public int getStartHour() {
        return startHour;
    }

    public void setStartHour(int startHour) {
        this.startHour = startHour;
    }

    public int getEndHour() {
        return endHour;
    }

    public void setEndHour(int endHour) {
        this.endHour = endHour;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}

class RoomDto {
    private int capacity;
    private List<ReservationDto> reservations = new ArrayList<>();

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public List<ReservationDto> getReservations() {
        return reservations;
    }
}

class ReservationService {
    private boolean overlaps(ReservationDto reservation, ⟦s01:type⟧int otherStart, int otherEnd) {
        return reservation.getStartHour() < otherEnd && ⟦s02:cond⟧otherStart < reservation.getEndHour();
    }

    private boolean conflictsWith(ReservationDto reservation, int requestedStart, int requestedEnd) {
        return !reservation.getStatus().equals("CANCELLED") && ⟦s03:call⟧overlaps(reservation, requestedStart, requestedEnd);
    }

    public void confirmReservation(ReservationDto reservation) {
        if (!reservation.getStatus().equals("REQUESTED")) {
            throw ⟦s04:syntax⟧new IllegalStateException();
        }
        reservation.setStatus("CONFIRMED");
    }

    public void cancelReservation(ReservationDto reservation) {
        if (reservation.getStatus().equals("CANCELLED")) {
            throw new IllegalStateException();
        }
        reservation.setStatus("CANCELLED");
    }

    public boolean isConfirmed(ReservationDto reservation) {
        return reservation.getStatus().equals("CONFIRMED");
    }

    public boolean isFree(RoomDto room, int startHour, int endHour) {
        for (ReservationDto reservation : room.getReservations()) {
            if (⟦s05:call⟧conflictsWith(reservation, startHour, endHour)) {
                return false;
            }
        }
        return ⟦s06:return⟧true;
    }

    public ⟦s07:type⟧ReservationDto createReservation(RoomDto room, GuestDto guest⟦s08:syntax⟧, int startHour, int endHour) {
        if (guest.⟦s09:call⟧getPartySize() > ⟦s10:cond⟧room.getCapacity()) {
            throw new IllegalArgumentException();
        }
        if (!isFree(⟦s11:arg⟧room, startHour, endHour)) {
            throw new IllegalStateException();
        }
        ReservationDto reservation = new ReservationDto();
        reservation.setGuest(guest);
        reservation.setStartHour(⟦s12:arg⟧startHour);
        reservation.setEndHour(endHour);
        room.getReservations().add(reservation);
        return reservation;
    }

    public int countReservations(RoomDto room) {
        return room.getReservations().size();
    }
}
//---HARNESS---
class Harness {
    static GuestDto guest(String guestName, int partySize) {
        GuestDto guest = new GuestDto();
        guest.setGuestName(guestName);
        guest.setPartySize(partySize);
        return guest;
    }

    public static void main(String[] args) {
        ReservationService service = new ReservationService();
        RoomDto room = new RoomDto();
        room.setCapacity(4);
        GuestDto couple = guest("G", 2);
        GuestDto crowd = guest("H", 9);
        ReservationDto morning = service.createReservation(room, couple, 10, 12);
        System.out.println(service.isConfirmed(morning));
        service.confirmReservation(morning);
        System.out.println(service.isConfirmed(morning));
        System.out.println(service.isFree(room, 11, 13));
        System.out.println(service.isFree(room, 12, 14));
        boolean conflictRejected = false;
        try {
            service.createReservation(room, couple, 11, 13);
        } catch (IllegalStateException e) {
            conflictRejected = true;
        }
        System.out.println(conflictRejected);
        boolean crowdRejected = false;
        try {
            service.createReservation(room, crowd, 20, 22);
        } catch (IllegalArgumentException e) {
            crowdRejected = true;
        }
        System.out.println(crowdRejected);
        service.createReservation(room, couple, 12, 14);
        System.out.println(service.countReservations(room));
        service.cancelReservation(morning);
        System.out.println(service.isConfirmed(morning));
        System.out.println(service.isFree(room, 10, 12));
        boolean confirmRejected = false;
        try {
            service.confirmReservation(morning);
        } catch (IllegalStateException e) {
            confirmRejected = true;
        }
        System.out.println(confirmRejected);
        boolean cancelRejected = false;
        try {
            service.cancelReservation(morning);
        } catch (IllegalStateException e) {
            cancelRejected = true;
        }
        System.out.println(cancelRejected);
    }
}
