record Booking(int nightlyCents, int nights, int adults) {}

class Folio {
    static int amountDue(Booking b, boolean withTax, boolean roomOnly, boolean audit) {
        int room = b.nightlyCents() * b.nights();
        if (b.nights() >= 7) {
            room = room - room * 10 / 100;
        }
        if (audit) {
            System.err.println("UPDATE folio SET room=" + room + " WHERE nights=" + b.nights());
        }
        if (roomOnly) {
            return room;
        }
        int all = b.nightlyCents() * b.nights();
        if (b.nights() >= 7) {
            all = all - all * 10 / 100;
        }
        if (withTax) {
            all += b.adults() * b.nights() * 250;
        }
        return all;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(Folio.amountDue(new Booking(10000, 8, 2), true, false, false));
    }
}
