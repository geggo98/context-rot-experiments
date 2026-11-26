import java.util.List;
import java.util.Map;

// status code: 0 vacant, 1 taken, 2 held
final class Cents {
    static int raisedBy(int amount, int other) { return amount + other; }
    static int scaledBy(int amount, int factor) { return amount * factor; }
    static int halved(int amount) { return amount / 2; }
    static int cappedAt(int amount, int ceiling) { return amount > ceiling ? ceiling : amount; }
}

final class Stay {
    static final int MINUTES_PER_HOUR = 60;
    static int minutes(Map<String, Object> stay) { return (int) stay.get("leftAt") - (int) stay.get("enteredAt"); }
    static int startedBlocks(Map<String, Object> stay, int blockMinutes) { return (minutes(stay) + blockMinutes - 1) / blockMinutes; }
    static int startedHours(Map<String, Object> stay) { return startedBlocks(stay, MINUTES_PER_HOUR); }
    static Map<String, Object> shortenedBy(Map<String, Object> stay, int freeMinutes) {
        int leftAt = (int) stay.get("leftAt");
        return Map.of("enteredAt", Math.min((int) stay.get("enteredAt") + freeMinutes, leftAt), "leftAt", leftAt);
    }
}

final class SpotStatus {
    static boolean isTaken(Map<String, Object> status) { return (int) status.get("code") == 1; }
}

final class Spot {
    static final int CENTS_PER_KILOWATT = 5;
    static int priced(Map<String, Object> spot, int fee, Map<String, Object> stay) {
        return switch ((String) spot.get("kind")) {
            case "charging" -> Cents.raisedBy(fee, Cents.scaledBy((int) spot.get("kilowatts") * CENTS_PER_KILOWATT, Stay.startedHours(stay)));
            case "accessible" -> Cents.halved(fee);
            default -> fee;
        };
    }
}

final class Tariff {
    static int charge(Map<String, Object> tariff, Map<String, Object> stay) {
        return tariff.get("kind").equals("day") ? DayTariff.charge(tariff, stay) : NightTariff.charge(tariff, stay);
    }
}
final class DayTariff {
    static final int HOURS_PER_DAY = 24;
    static int charge(Map<String, Object> tariff, Map<String, Object> stay) {
        if (Stay.minutes(stay) <= (int) tariff.get("graceMinutes")) { return 0; }
        int hours = Stay.startedHours(stay);
        int fullDays = Cents.scaledBy((int) tariff.get("dailyCap"), hours / HOURS_PER_DAY);
        int restOfDay = Cents.cappedAt(Cents.scaledBy((int) tariff.get("hourlyRate"), hours % HOURS_PER_DAY), (int) tariff.get("dailyCap"));
        return Cents.raisedBy(fullDays, restOfDay);
    }
}
final class NightTariff {
    static final int MINUTES_PER_NIGHT = 720;
    static int charge(Map<String, Object> tariff, Map<String, Object> stay) {
        return Cents.scaledBy((int) tariff.get("flatRate"), Stay.startedBlocks(stay, MINUTES_PER_NIGHT));
    }
}

final class SeasonTicket {
    static Map<String, Object> billable(Map<String, Object> ticket, Map<String, Object> stay) {
        return Stay.shortenedBy(stay, (int) ticket.get("includedMinutes"));
    }
}

record Cashier(Map<String, Object> tariff) {
    int dueFor(Map<String, Object> spot, Map<String, Object> stay) { return Spot.priced(spot, Tariff.charge(tariff, stay), stay); }
    int dueForHolder(Map<String, Object> spot, Map<String, Object> stay, Map<String, Object> ticket) { return dueFor(spot, SeasonTicket.billable(ticket, stay)); }
    int dayRevenue(List<Map<String, Object>> visits) {
        return visits.stream().map(visit -> dueFor((Map<String, Object>) visit.get("spot"), (Map<String, Object>) visit.get("stay"))).reduce(0, Cents::raisedBy);
    }
}

final class Gate {
    static Map<String, Object> arrive(Map<String, Object> status, String plate, int now) {
        return switch ((int) status.get("code")) {
            case 0 -> Map.of("code", 1, "plate", plate, "since", now);
            case 2 -> status.get("holder").equals(plate) ? Map.of("code", 1, "plate", plate, "since", now) : status;
            default -> status;
        };
    }
    static Map<String, Object> depart(Map<String, Object> status) { return SpotStatus.isTaken(status) ? Map.of("code", 0) : status; }
    static Map<String, Object> stayUntil(Map<String, Object> taken, int now) { return Map.of("enteredAt", taken.get("since"), "leftAt", now); }
}
//---HARNESS---
class Harness {
    static void hshow(Map<String, Object> hx) { System.out.println(hx.get("code") + " " + SpotStatus.isTaken(hx)); }
    public static void main(String[] args) {
        Cashier hday = new Cashier(Map.of("kind", "day", "hourlyRate", 250, "dailyCap", 1800, "graceMinutes", 10));
        Cashier hnight = new Cashier(Map.of("kind", "night", "flatRate", 600));
        Map<String, Object> hstd = Map.of("kind", "standard"), hev = Map.of("kind", "charging", "kilowatts", 11), hacc = Map.of("kind", "accessible");
        Map<String, Object> hshort = Map.of("enteredAt", 100, "leftAt", 105), hmid = Map.of("enteredAt", 100, "leftAt", 195), hlong = Map.of("enteredAt", 0, "leftAt", 3000);
        Map<String, Object> hpass = Map.of("holder", "ABC", "includedMinutes", 60);
        System.out.println(hday.dueFor(hstd, hshort));
        System.out.println(hday.dueFor(hstd, hmid));
        System.out.println(hday.dueFor(hstd, hlong));
        System.out.println(hday.dueFor(hev, hmid));
        System.out.println(hday.dueFor(hacc, hlong));
        System.out.println(hnight.dueFor(hstd, hmid));
        System.out.println(hnight.dueFor(hev, hlong));
        System.out.println(hnight.dueFor(hacc, hmid));
        System.out.println(hday.dueForHolder(hev, hmid, hpass));
        System.out.println(hday.dueForHolder(hstd, hshort, hpass));
        Map<String, Object> hv1 = Map.of("spot", hstd, "stay", hmid), hv2 = Map.of("spot", hev, "stay", hlong), hv3 = Map.of("spot", hacc, "stay", hshort);
        List<Map<String, Object>> hvisits = List.of(hv1, hv2, hv3);
        System.out.println(hday.dayRevenue(hvisits));
        System.out.println(hnight.dayRevenue(hvisits));
        hshow(Gate.arrive(Map.of("code", 0), "ABC", 100));
        hshow(Gate.arrive(Map.of("code", 2, "holder", "ABC"), "ABC", 100));
        hshow(Gate.arrive(Map.of("code", 2, "holder", "ABC"), "XYZ", 100));
        hshow(Gate.arrive(Map.of("code", 1, "plate", "ABC", "since", 50), "XYZ", 100));
        hshow(Gate.depart(Map.of("code", 1, "plate", "ABC", "since", 50)));
        hshow(Gate.depart(Map.of("code", 0)));
        hshow(Gate.depart(Map.of("code", 2, "holder", "ABC")));
        System.out.println(Stay.minutes(Gate.stayUntil(Map.of("code", 1, "plate", "ABC", "since", 100), 400)));
    }
}
