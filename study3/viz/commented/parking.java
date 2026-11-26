import java.util.List;

/**
 * A money amount in cents. Integer arithmetic only, so rounding is
 * always explicit (halving rounds down).
 */
record Cents(int amount) {
    Cents raisedBy(Cents other) { return new Cents(amount + other.amount); }
    Cents scaledBy(int factor) { return new Cents(amount * factor); }
    Cents halved() { return new Cents(amount / 2); }
    Cents cappedAt(Cents ceiling) { return amount > ceiling.amount ? ceiling : this; }
}

/**
 * One parking stay; entry and exit are clock readings in minutes.
 */
record Stay(int enteredAt, int leftAt) {
    static final int MINUTES_PER_HOUR = 60;
    int minutes() { return leftAt - enteredAt; }
    // Every started block is billed in full: 61 minutes count as two hours.
    int startedBlocks(int blockMinutes) { return (minutes() + blockMinutes - 1) / blockMinutes; }
    int startedHours() { return startedBlocks(MINUTES_PER_HOUR); }
    // Free minutes move the entry forward, but never past the exit, so the stay cannot become negative.
    Stay shortenedBy(int freeMinutes) { return new Stay(Math.min(enteredAt + freeMinutes, leftAt), leftAt); }
}

/**
 * Occupancy of a single spot: free, occupied by a car since a minute, or
 * reserved for one holder (identified by licence plate).
 */
sealed interface SpotStatus permits Vacant, Taken, Held {
    default boolean isTaken() { return this instanceof Taken; }
}
record Vacant() implements SpotStatus {}
record Taken(String plate, int since) implements SpotStatus {}
record Held(String holder) implements SpotStatus {}

/**
 * The kind of spot adjusts the tariff fee for the stay.
 */
sealed interface Spot permits StandardSpot, ChargingSpot, AccessibleSpot {
    Cents priced(Cents fee, Stay stay);
}
record StandardSpot() implements Spot {
    public Cents priced(Cents fee, Stay stay) { return fee; }
}
record ChargingSpot(int kilowatts) implements Spot {
    static final int CENTS_PER_KILOWATT = 5;
    // Charging surcharge on top of the fee: 5 cents per kW of charger power for every started hour.
    public Cents priced(Cents fee, Stay stay) {
        return fee.raisedBy(new Cents(kilowatts * CENTS_PER_KILOWATT).scaledBy(stay.startedHours()));
    }
}
// Accessible spots pay half the tariff fee, rounded down to the cent.
record AccessibleSpot() implements Spot {
    public Cents priced(Cents fee, Stay stay) { return fee.halved(); }
}

// Turns the length of a stay into a base fee, before any spot adjustment.
sealed interface Tariff permits DayTariff, NightTariff {
    Cents charge(Stay stay);
}
/**
 * Hourly tariff with a grace period and a daily cap.
 * Stays up to the grace period are free. Otherwise each complete 24 started hours
 * cost the daily cap, and the remaining hours cost the hourly rate, but never more
 * than the daily cap, so a long stay is never dearer than full days.
 */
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
// Night tariff: a flat rate for every started 12-hour night (720 minutes), no grace period.
record NightTariff(Cents flatRate) implements Tariff {
    static final int MINUTES_PER_NIGHT = 720;
    public Cents charge(Stay stay) { return flatRate.scaledBy(stay.startedBlocks(MINUTES_PER_NIGHT)); }
}

/**
 * A season ticket includes free minutes per stay; only the time after them is billed.
 */
record SeasonTicket(String holder, int includedMinutes) {
    Stay billable(Stay stay) { return stay.shortenedBy(includedMinutes); }
}

record Visit(Spot spot, Stay stay) {}

/**
 * Computes the amount due: first the tariff prices the stay, then the spot adjusts that fee.
 */
record Cashier(Tariff tariff) {
    Cents dueFor(Spot spot, Stay stay) { return spot.priced(tariff.charge(stay), stay); }
    // Holders pay only for the time after their included minutes; this also shortens the hours a charging surcharge counts.
    Cents dueForHolder(Spot spot, Stay stay, SeasonTicket ticket) { return dueFor(spot, ticket.billable(stay)); }
    // Sum of all visits at regular prices; season tickets are not taken into account here.
    Cents dayRevenue(List<Visit> visits) {
        return visits.stream().map(visit -> dueFor(visit.spot(), visit.stay())).reduce(new Cents(0), Cents::raisedBy);
    }
}

/**
 * Entry and exit rules for a spot, as pure state transitions.
 */
final class Gate {
    // A car may take a vacant spot or the spot held for its own plate; otherwise the spot stays unchanged.
    static SpotStatus arrive(SpotStatus status, String plate, int now) {
        return switch (status) {
            case Vacant vacant -> new Taken(plate, now);
            case Held held when held.holder().equals(plate) -> new Taken(plate, now);
            case Held held -> held;
            case Taken taken -> taken;
        };
    }
    // Leaving frees an occupied spot; a vacant or held spot is not affected.
    static SpotStatus depart(SpotStatus status) { return status.isTaken() ? new Vacant() : status; }
    static Stay stayUntil(Taken taken, int now) { return new Stay(taken.since(), now); }
}
