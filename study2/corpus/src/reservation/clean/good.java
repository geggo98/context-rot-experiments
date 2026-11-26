record Booking(int nightlyCents, int nights, int adults) {
    int roomCents() {
        return nightlyCents * nights;
    }

    int adultNights() {
        return adults * nights;
    }
}

class Folio {
    private static final int LONG_STAY_NIGHTS = 7;
    private static final int LONG_STAY_PERCENT = 10;
    private static final int CITY_TAX_CENTS = 250;

    static int amountDue(Booking booking) {
        return discountedRoom(booking) + cityTax(booking);
    }

    private static int discountedRoom(Booking booking) {
        int room = booking.roomCents();
        return booking.nights() >= LONG_STAY_NIGHTS ? room - room * LONG_STAY_PERCENT / 100 : room;
    }

    private static int cityTax(Booking booking) {
        return booking.adultNights() * CITY_TAX_CENTS;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(Folio.amountDue(new Booking(10000, 8, 2)));
    }
}
