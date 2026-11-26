import java.util.List;

/** Money amount in euro cents; integer arithmetic avoids rounding drift. */
record Price(int cents) {
    static final int WHOLE_PERCENT = 100;
    Price plus(Price addend) { return new Price(cents + addend.cents); }
    Price times(int multiple) { return new Price(cents * multiple); }
    // Percentage of this price; integer division truncates fractions of a cent.
    Price share(int percent) { return new Price(cents * percent / WHOLE_PERCENT); }
    Price atMost(Price cap) { return cents < cap.cents ? this : cap; }
}

/**
 * Rental period between two day numbers. Every rental is billed for at least one day,
 * even when pickup and drop-off fall on the same day.
 */
record Period(int pickupDay, int dropoffDay) {
    static final int DAYS_PER_WEEK = 7;
    int days() { return Math.max(dropoffDay - pickupDay, 1); }
    int weeks() { return days() / DAYS_PER_WEEK; }
    int oddDays() { return days() % DAYS_PER_WEEK; }
}

/** Odometer readings in kilometres at pickup and at return. */
record Mileage(int kmOut, int kmIn) {
    int driven() { return kmIn - kmOut; }
    int over(int allowance) { return Math.max(driven() - allowance, 0); }
}

/**
 * Lifecycle of a rental: Reserved, then OnRoad, then Returned; a reservation may end as Cancelled.
 * Only Reserved and OnRoad are open, i.e. still occupy a vehicle.
 */
sealed interface RentalState permits Reserved, OnRoad, Returned, Cancelled {
    default boolean isOpen() { return this instanceof Reserved || this instanceof OnRoad; }
}
record Reserved(String customer, int validUntil) implements RentalState {}
record OnRoad(String customer, int pickedUpOn, int kmAtPickup) implements RentalState {}
record Returned(Period period, Mileage mileage) implements RentalState {}
record Cancelled(int cancelledOn) implements RentalState {}

/**
 * Vehicle class with its own daily rate and kilometre pricing.
 * Kilometre charges apply only to distance beyond a free allowance per rental day.
 */
sealed interface Vehicle permits Compact, Van, Electric {
    Price dailyRate();
    Price kmCharge(Mileage mileage, Period period);
}
// Small car: 39.00 per day, 150 free km per day, 0.25 per extra km.
record Compact() implements Vehicle {
    static final int BASE_CENTS = 3900, FREE_KM_PER_DAY = 150, CENTS_PER_EXTRA_KM = 25;
    public Price dailyRate() { return new Price(BASE_CENTS); }
    public Price kmCharge(Mileage mileage, Period period) { return new Price(CENTS_PER_EXTRA_KM).times(mileage.over(FREE_KM_PER_DAY * period.days())); }
}
// Van: 69.00 per day plus 10.00 per started 500 kg payload; 100 free km per day, then 0.40 per km.
record Van(int payloadKg) implements Vehicle {
    static final int BASE_CENTS = 6900, PAYLOAD_STEP_KG = 500, CENTS_PER_STEP = 1000, FREE_KM_PER_DAY = 100, CENTS_PER_EXTRA_KM = 40;
    int startedSteps() { return (payloadKg + PAYLOAD_STEP_KG - 1) / PAYLOAD_STEP_KG; }
    public Price dailyRate() { return new Price(BASE_CENTS).plus(new Price(CENTS_PER_STEP).times(startedSteps())); }
    public Price kmCharge(Mileage mileage, Period period) { return new Price(CENTS_PER_EXTRA_KM).times(mileage.over(FREE_KM_PER_DAY * period.days())); }
}
// Electric car: daily rate grows with battery size (0.20 per kWh); distance is never charged.
record Electric(int batteryKwh) implements Vehicle {
    static final int BASE_CENTS = 5000, RATE_PER_KWH = 20;
    public Price dailyRate() { return new Price(BASE_CENTS + batteryKwh * RATE_PER_KWH); }
    public Price kmCharge(Mileage mileage, Period period) { return new Price(0); }
}

/** Insurance option: a premium for the period and the share of a damage the customer pays. */
sealed interface Coverage permits LiabilityOnly, PartialCover, FullCover {
    Price premium(Period period);
    Price ownShare(Price damage);
}
// No premium, but the customer pays any damage in full.
record LiabilityOnly() implements Coverage {
    public Price premium(Period period) { return new Price(0); }
    public Price ownShare(Price damage) { return damage; }
}
// 9.00 per day; the customer pays damage up to the agreed deductible.
record PartialCover(Price deductible) implements Coverage {
    static final int CENTS_PER_DAY = 900;
    public Price premium(Period period) { return new Price(CENTS_PER_DAY).times(period.days()); }
    public Price ownShare(Price damage) { return damage.atMost(deductible); }
}
// 18.00 per day, billed for at most 14 days; the customer pays no damage.
record FullCover() implements Coverage {
    static final int CENTS_PER_DAY = 1800, MAX_BILLED_DAYS = 14;
    public Price premium(Period period) { return new Price(CENTS_PER_DAY).times(Math.min(period.days(), MAX_BILLED_DAYS)); }
    public Price ownShare(Price damage) { return new Price(0); }
}

/** Driver of the vehicle; drivers under 25 pay a young-driver surcharge of 12.00 per day. */
record Driver(String licence, int age) {
    static final int YOUNG_BELOW = 25, YOUNG_CENTS_PER_DAY = 1200;
    Price surcharge(Period period) { return age < YOUNG_BELOW ? new Price(YOUNG_CENTS_PER_DAY).times(period.days()) : new Price(0); }
}

/** A concluded rental: what was rented, how it was insured, for how long and how far it was driven. */
record Agreement(Vehicle vehicle, Coverage coverage, Period period, Mileage mileage) {}

/**
 * Computes invoice amounts. The season percentage (100 = regular price) adjusts only the rent,
 * not kilometre charges, premiums or surcharges.
 */
record Invoicer(int seasonPercent) {
    static final int PAID_DAYS_PER_WEEK = 5;
    /**
     * Rent for the vehicle: each full week costs only five daily rates (two days free),
     * remaining days cost the full daily rate.
     */
    Price rent(Vehicle vehicle, Period period) {
        Price rate = vehicle.dailyRate();
        return rate.times(period.weeks() * PAID_DAYS_PER_WEEK).plus(rate.times(period.oddDays())).share(seasonPercent);
    }
    Price total(Agreement agreement) {
        Vehicle vehicle = agreement.vehicle();
        Period period = agreement.period();
        return rent(vehicle, period).plus(vehicle.kmCharge(agreement.mileage(), period)).plus(agreement.coverage().premium(period));
    }
    Price totalWithDriver(Agreement agreement, Driver driver) { return total(agreement).plus(driver.surcharge(agreement.period())); }
    // Base invoice plus the part of the damage the coverage leaves to the customer.
    Price afterDamage(Agreement agreement, Price damage) { return total(agreement).plus(agreement.coverage().ownShare(damage)); }
    // Sum of base invoices; driver surcharges and damages are not included.
    Price monthRevenue(List<Agreement> agreements) { return agreements.stream().map(this::total).reduce(new Price(0), Price::plus); }
}

/** State transitions at the counter; an action that does not apply leaves the state unchanged. */
final class RentalDesk {
    /**
     * Hands the vehicle to the customer. A reservation that has expired is cancelled instead,
     * and a reservation for a different customer stays as it is.
     */
    static RentalState handOver(RentalState state, String customer, int today, int kmNow) {
        return switch (state) {
            case Reserved reserved when today > reserved.validUntil() -> new Cancelled(today);
            case Reserved reserved when reserved.customer().equals(customer) -> new OnRoad(customer, today, kmNow);
            case Reserved reserved -> reserved;
            default -> state;
        };
    }
    // Closes a running rental and records the period and mileage that are billed later.
    static RentalState takeBack(RentalState state, int today, int kmNow) {
        return state instanceof OnRoad onRoad ? new Returned(new Period(onRoad.pickedUpOn(), today), new Mileage(onRoad.kmAtPickup(), kmNow)) : state;
    }
    // Only a reservation can be cancelled; a vehicle already on the road cannot.
    static RentalState cancel(RentalState state, int today) { return state instanceof Reserved ? new Cancelled(today) : state; }
}
