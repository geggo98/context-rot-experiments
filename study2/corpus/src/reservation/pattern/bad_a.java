record Reservation(int priceCents, String plan) {
    int cancellationFee(int daysBeforeArrival) {
        if (plan.equals("FLEX")) {
            if (daysBeforeArrival >= 2) {
                return 0;
            } else {
                return priceCents * 20 / 100;
            }
        } else if (plan.equals("SEMI")) {
            if (daysBeforeArrival >= 7) {
                return 0;
            } else {
                return priceCents * 50 / 100;
            }
        } else {
            return priceCents;
        }
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(new Reservation(20000, "FLEX").cancellationFee(1) + " " + new Reservation(20000, "SEMI").cancellationFee(10) + " " + new Reservation(20000, "SAVER").cancellationFee(10));
    }
}
