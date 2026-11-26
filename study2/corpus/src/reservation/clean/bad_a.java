record Booking(int nightlyCents, int nights, int adults) {}

class Folio {
    static int amountDue(Booking booking) {
        int rate = booking.nightlyCents();
        int stayLength = booking.nights();
        int people = booking.adults();
        int roomTotal = 0;
        int night = 0;
        while (night < stayLength) {
            roomTotal = roomTotal + rate;
            night = night + 1;
        }
        int reduction;
        if (stayLength >= 7) {
            reduction = roomTotal * 10 / 100;
        } else {
            reduction = 0;
        }
        int reduced = roomTotal - reduction;
        int taxPerNight = people * 250;
        int taxTotal = taxPerNight * stayLength;
        int result = reduced + taxTotal;
        return result;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(Folio.amountDue(new Booking(10000, 8, 2)));
    }
}
