import java.util.List;

record Cents(int amount) {
    Cents raisedBy(Cents other) { return new Cents(amount + other.amount); }
    Cents scaledBy(int factor) { return new Cents(amount * factor); }
    Cents halved() { return new Cents(amount / 2); }
    Cents cappedAt(Cents ceiling) { return amount > ceiling.amount ? ceiling : this; }
}

record Stay(int enteredAt, int leftAt) {
    static final int MINUTES_PER_HOUR = 60;
    int minutes() { return leftAt - enteredAt; }
    int startedBlocks(int blockMinutes) { return (minutes() + blockMinutes - 1) / blockMinutes; }
    int startedHours() { return startedBlocks(MINUTES_PER_HOUR); }
    Stay shortenedBy(int freeMinutes) { return new Stay(Math.min(enteredAt + freeMinutes, leftAt), leftAt); }
}

sealed interface SpotStatus permits Vacant, Taken, Held {
    default boolean isTaken() { return this instanceof Taken; }
}
record Vacant() implements SpotStatus {}
record Taken(String plate, int since) implements SpotStatus {}
record Held(String holder) implements SpotStatus {}

sealed interface Spot permits StandardSpot, ChargingSpot, AccessibleSpot {
    Cents priced(Cents fee, Stay stay);
}
record StandardSpot() implements Spot {
    public Cents priced(Cents fee, Stay stay) { return fee; }
}
record ChargingSpot(int kilowatts) implements Spot {
    static final int CENTS_PER_KILOWATT = 5;
    public Cents priced(Cents fee, Stay stay) {
        return fee.raisedBy(new Cents(kilowatts * CENTS_PER_KILOWATT).scaledBy(stay.startedHours()));
    }
}
record AccessibleSpot() implements Spot {
    public Cents priced(Cents fee, Stay stay) { return fee.halved(); }
}

sealed interface Tariff permits DayTariff, NightTariff {
    Cents charge(Stay stay);
}
record DayTariff(Cents hourlyRate, Cents dailyCap, int graceMinutes) implements Tariff {
    static final int HOURS_PER_DAY = 24;
    public Cents charge(Stay stay) {
        if (stay.minutes() <= graceMinutes) { return new Cents(0); }
        int hours = stay.startedHours();
        Cents fullDays = dailyCap.scaledBy(hours / HOURS_PER_DAY);
        Cents restOfDay = hourlyRate.scaledBy(hours % HOURS_PER_DAY).cappedAt(dailyCap);
        return fullDays.raisedBy(restOfDay);
    }
}
record NightTariff(Cents flatRate) implements Tariff {
    static final int MINUTES_PER_NIGHT = 720;
    public Cents charge(Stay stay) { return flatRate.scaledBy(stay.startedBlocks(MINUTES_PER_NIGHT)); }
}

record SeasonTicket(String holder, int includedMinutes) {
    Stay billable(Stay stay) { return stay.shortenedBy(includedMinutes); }
}

record Visit(Spot spot, Stay stay) {}

record Cashier(Tariff tariff) {
    Cents dueFor(Spot spot, Stay stay) { return spot.priced(tariff.charge(stay), stay); }
    Cents dueForHolder(Spot spot, Stay stay, SeasonTicket ticket) { return dueFor(spot, ticket.billable(stay)); }
    Cents dayRevenue(List<Visit> visits) {
        return visits.stream().map(visit -> dueFor(visit.spot(), visit.stay())).reduce(new Cents(0), Cents::raisedBy);
    }
}

final class Gate {
    static SpotStatus arrive(SpotStatus status, String plate, int now) {
        return switch (status) {
            case Vacant vacant -> new Taken(plate, now);
            case Held held when held.holder().equals(plate) -> new Taken(plate, now);
            case Held held -> held;
            case Taken taken -> taken;
        };
    }
    static SpotStatus depart(SpotStatus status) { return status.isTaken() ? new Vacant() : status; }
    static Stay stayUntil(Taken taken, int now) { return new Stay(taken.since(), now); }
}
//---HARNESS---
class Harness {
    static int hcode(SpotStatus hx) { return hx instanceof Vacant ? 0 : hx instanceof Taken ? 1 : 2; }
    static void hshow(SpotStatus hx) { System.out.println(hcode(hx) + " " + hx.isTaken()); }
    public static void main(String[] args) {
        Cashier hday = new Cashier(new DayTariff(new Cents(250), new Cents(1800), 10));
        Cashier hnight = new Cashier(new NightTariff(new Cents(600)));
        Spot hstd = new StandardSpot(), hev = new ChargingSpot(11), hacc = new AccessibleSpot();
        Stay hshort = new Stay(100, 105), hmid = new Stay(100, 195), hlong = new Stay(0, 3000);
        SeasonTicket hpass = new SeasonTicket("ABC", 60);
        System.out.println(hday.dueFor(hstd, hshort).amount());
        System.out.println(hday.dueFor(hstd, hmid).amount());
        System.out.println(hday.dueFor(hstd, hlong).amount());
        System.out.println(hday.dueFor(hev, hmid).amount());
        System.out.println(hday.dueFor(hacc, hlong).amount());
        System.out.println(hnight.dueFor(hstd, hmid).amount());
        System.out.println(hnight.dueFor(hev, hlong).amount());
        System.out.println(hnight.dueFor(hacc, hmid).amount());
        System.out.println(hday.dueForHolder(hev, hmid, hpass).amount());
        System.out.println(hday.dueForHolder(hstd, hshort, hpass).amount());
        List<Visit> hvisits = List.of(new Visit(hstd, hmid), new Visit(hev, hlong), new Visit(hacc, hshort));
        System.out.println(hday.dayRevenue(hvisits).amount());
        System.out.println(hnight.dayRevenue(hvisits).amount());
        hshow(Gate.arrive(new Vacant(), "ABC", 100));
        hshow(Gate.arrive(new Held("ABC"), "ABC", 100));
        hshow(Gate.arrive(new Held("ABC"), "XYZ", 100));
        hshow(Gate.arrive(new Taken("ABC", 50), "XYZ", 100));
        hshow(Gate.depart(new Taken("ABC", 50)));
        hshow(Gate.depart(new Vacant()));
        hshow(Gate.depart(new Held("ABC")));
        System.out.println(Gate.stayUntil(new Taken("ABC", 100), 400).minutes());
    }
}
