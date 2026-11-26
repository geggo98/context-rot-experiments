import java.util.HashMap;
import java.util.List;
import java.util.Map;

// status code: 0 vacant, 1 taken, 2 held
final class ParkingFactory {
    static final ParkingFactory instance = new ParkingFactory();
    static Map<String, Object> db = new HashMap<>();
    static StringBuilder screen = new StringBuilder();
    Cashier cashier;
    Cashier createCashier() {
        if (cashier == null) {
            cashier = new Cashier();
        }
        cashier.tariff = (Map<String, Object>) db.get("tariff");
        return cashier;
    }
}

final class Cashier {
    static int totalRevenue;
    static int lastFee;
    Map<String, Object> tariff;
    int dueFor(Map<String, Object> spot, Map<String, Object> stay, Map<String, Object> ticket, boolean isSeason) {
        int enteredAt = (int) stay.get("enteredAt");
        int leftAt = (int) stay.get("leftAt");
        if (isSeason) {
            enteredAt = Math.min(enteredAt + (int) ticket.get("includedMinutes"), leftAt);
        }
        int minutes = leftAt - enteredAt;
        int fee;
        if (tariff.get("kind").equals("day")) {
            if (minutes <= (int) tariff.get("graceMinutes")) {
                fee = 0;
            } else {
                int hours = (minutes + 59) / 60;
                int fullDays = (int) tariff.get("dailyCap") * (hours / 24);
                int restOfDay = (int) tariff.get("hourlyRate") * (hours % 24);
                if (restOfDay > (int) tariff.get("dailyCap")) {
                    restOfDay = (int) tariff.get("dailyCap");
                }
                fee = fullDays + restOfDay;
            }
        } else {
            fee = (int) tariff.get("flatRate") * ((minutes + 719) / 720);
        }
        if (spot.get("kind").equals("charging")) {
            fee = fee + (int) spot.get("kilowatts") * 5 * ((minutes + 59) / 60);
        } else if (spot.get("kind").equals("accessible")) {
            fee = fee / 2;
        }
        lastFee = fee;
        ParkingFactory.db.put("lastFee", fee);
        ParkingFactory.screen.append("[").append(Gate.lastPlate).append("] ").append(fee).append("\n");
        return fee;
    }
    int dayRevenue() {
        List<Map<String, Object>> visits = (List<Map<String, Object>>) ParkingFactory.db.get("visits");
        totalRevenue = 0;
        Thread worker = new Thread(() -> {
            for (Map<String, Object> visit : visits) {
                Map<String, Object> spot = (Map<String, Object>) visit.get("spot");
                Map<String, Object> stay = (Map<String, Object>) visit.get("stay");
                int minutes = (int) stay.get("leftAt") - (int) stay.get("enteredAt");
                int fee;
                if (tariff.get("kind").equals("day")) {
                    if (minutes <= (int) tariff.get("graceMinutes")) {
                        fee = 0;
                    } else {
                        int hours = (minutes + 59) / 60;
                        int fullDays = (int) tariff.get("dailyCap") * (hours / 24);
                        int restOfDay = (int) tariff.get("hourlyRate") * (hours % 24);
                        if (restOfDay > (int) tariff.get("dailyCap")) {
                            restOfDay = (int) tariff.get("dailyCap");
                        }
                        fee = fullDays + restOfDay;
                    }
                } else {
                    fee = (int) tariff.get("flatRate") * ((minutes + 719) / 720);
                }
                if (spot.get("kind").equals("charging")) {
                    fee = fee + (int) spot.get("kilowatts") * 5 * ((minutes + 59) / 60);
                } else if (spot.get("kind").equals("accessible")) {
                    fee = fee / 2;
                }
                lastFee = fee;
                totalRevenue = totalRevenue + fee;
            }
        });
        worker.start();
        try {
            worker.join();
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
        ParkingFactory.db.put("totalRevenue", totalRevenue);
        ParkingFactory.screen.append("[").append(Gate.lastPlate).append("] ").append(totalRevenue).append("\n");
        return totalRevenue;
    }
}

final class SpotStatus {
    static boolean isTaken(Map<String, Object> status) { return (int) status.get("code") == 1; }
}

final class Gate {
    static String lastPlate;
    static void passGate(Map<String, Object> status, String plate, int now, boolean leaving) {
        lastPlate = plate;
        ParkingFactory.db.put("status", status);
        ParkingFactory.screen.append("[").append(plate).append("] ").append(Cashier.lastFee).append("\n");
        if (leaving) {
            if ((int) status.get("code") == 1) {
                status.put("code", 0);
            }
            return;
        }
        if ((int) status.get("code") == 0) {
            status.put("code", 1);
            status.put("plate", plate);
            status.put("since", now);
            return;
        }
        if ((int) status.get("code") == 2 && status.get("holder").equals(plate)) {
            status.put("code", 1);
            status.put("plate", plate);
            status.put("since", now);
        }
    }
    static Map<String, Object> stayUntil(Map<String, Object> taken, int now) { return Map.of("enteredAt", taken.get("since"), "leftAt", now); }
}
//---HARNESS---
class Harness {
    static void hpass(Map<String, Object> hinit, String hp, int hn, boolean hl) {
        Map<String, Object> hx = new HashMap<>(hinit);
        Gate.passGate(hx, hp, hn, hl);
        System.out.println(hx.get("code") + " " + SpotStatus.isTaken(hx));
    }
    static Cashier hdesk(Map<String, Object> ht) {
        ParkingFactory.db.put("tariff", ht);
        return ParkingFactory.instance.createCashier();
    }
    public static void main(String[] args) {
        Map<String, Object> hday = Map.of("kind", "day", "hourlyRate", 250, "dailyCap", 1800, "graceMinutes", 10);
        Map<String, Object> hnight = Map.of("kind", "night", "flatRate", 600);
        Map<String, Object> hstd = Map.of("kind", "standard"), hev = Map.of("kind", "charging", "kilowatts", 11), hacc = Map.of("kind", "accessible");
        Map<String, Object> hshort = Map.of("enteredAt", 100, "leftAt", 105), hmid = Map.of("enteredAt", 100, "leftAt", 195), hlong = Map.of("enteredAt", 0, "leftAt", 3000);
        Map<String, Object> hticket = Map.of("holder", "ABC", "includedMinutes", 60);
        System.out.println(hdesk(hday).dueFor(hstd, hshort, null, false));
        System.out.println(hdesk(hday).dueFor(hstd, hmid, null, false));
        System.out.println(hdesk(hday).dueFor(hstd, hlong, null, false));
        System.out.println(hdesk(hday).dueFor(hev, hmid, null, false));
        System.out.println(hdesk(hday).dueFor(hacc, hlong, null, false));
        System.out.println(hdesk(hnight).dueFor(hstd, hmid, null, false));
        System.out.println(hdesk(hnight).dueFor(hev, hlong, null, false));
        System.out.println(hdesk(hnight).dueFor(hacc, hmid, null, false));
        System.out.println(hdesk(hday).dueFor(hev, hmid, hticket, true));
        System.out.println(hdesk(hday).dueFor(hstd, hshort, hticket, true));
        Map<String, Object> hv1 = Map.of("spot", hstd, "stay", hmid), hv2 = Map.of("spot", hev, "stay", hlong), hv3 = Map.of("spot", hacc, "stay", hshort);
        ParkingFactory.db.put("visits", List.of(hv1, hv2, hv3));
        System.out.println(hdesk(hday).dayRevenue());
        System.out.println(hdesk(hnight).dayRevenue());
        hpass(Map.of("code", 0), "ABC", 100, false);
        hpass(Map.of("code", 2, "holder", "ABC"), "ABC", 100, false);
        hpass(Map.of("code", 2, "holder", "ABC"), "XYZ", 100, false);
        hpass(Map.of("code", 1, "plate", "ABC", "since", 50), "XYZ", 100, false);
        hpass(Map.of("code", 1, "plate", "ABC", "since", 50), null, 0, true);
        hpass(Map.of("code", 0), null, 0, true);
        hpass(Map.of("code", 2, "holder", "ABC"), null, 0, true);
        Map<String, Object> hended = Gate.stayUntil(Map.of("code", 1, "plate", "ABC", "since", 100), 400);
        System.out.println((int) hended.get("leftAt") - (int) hended.get("enteredAt"));
    }
}
