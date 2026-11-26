import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

class Reservations {
    static Map<String, Object> create(String room, String nightlyRate, String nights, String status) {
        Map<String, Object> reservation = new HashMap<>();
        reservation.put("room", room);
        reservation.put("rate", nightlyRate);
        reservation.put("nights", nights);
        reservation.put("status", status);
        return reservation;
    }

    static String charge(Map<String, Object> reservation) {
        BigDecimal rate = new BigDecimal((String) reservation.get("rate"));
        Object status = reservation.get("status");
        if ("CONFIRMED".equals(status)) {
            return rate.multiply(new BigDecimal((String) reservation.get("nights"))).toString();
        }
        if ("CANCELLED".equals(status)) {
            return rate.toString();
        }
        return "0";
    }

    static boolean canCheckIn(Map<String, Object> reservation) {
        return "CONFIRMED".equals(reservation.get("status"));
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Map<String, Object> held = Reservations.create("101", "89.50", "3", "CONFIRMED");
        Map<String, Object> dropped = Reservations.create("102", "89.50", "3", "CANCELLED");
        System.out.printf("%.2f %.2f %b%n", new BigDecimal(Reservations.charge(held)), new BigDecimal(Reservations.charge(dropped)), Reservations.canCheckIn(held));
    }
}
