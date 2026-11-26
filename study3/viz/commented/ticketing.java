import java.util.List;

/**
 * An amount of money in whole cents.
 * Percentage operations use integer division, so fractions of a cent are truncated.
 */
record Price(int cents) {
    static final int WHOLE_PERCENT = 100;
    Price plus(Price extra) { return new Price(cents + extra.cents); }
    Price times(int quantity) { return new Price(cents * quantity); }
    Price reducedBy(int percent) { return new Price(cents - cents * percent / WHOLE_PERCENT); }
    Price surchargedBy(int percent) { return new Price(cents + cents * percent / WHOLE_PERCENT); }
    // Rounds up to the next multiple of step cents, e.g. 4010 with step 50 becomes 4050.
    Price roundedUp(int step) { return new Price((cents + step - 1) / step * step); }
    Price atMost(Price cap) { return cents > cap.cents ? cap : this; }
}

/**
 * The seats of one performance: sold seats are paid for, reserved seats are held
 * but not yet paid. Both count against capacity.
 */
record Allotment(int capacity, int sold, int reserved) {
    static final int FULL_HOUSE = 100;
    int free() { return capacity - sold - reserved; }
    // Share of capacity taken by sold and reserved seats, in whole percent (0..100).
    int occupancy() { return (sold + reserved) * FULL_HOUSE / capacity; }
    boolean covers(int seats) { return seats <= free(); }
    Allotment withSold(int seats) { return new Allotment(capacity, sold + seats, reserved); }
    // Gives held seats back to the free pool; the reserved count never drops below zero.
    Allotment released(int seats) { return new Allotment(capacity, sold, Math.max(reserved - seats, 0)); }
}

/**
 * Lifecycle of ticket sales for a performance. Dates are plain day numbers.
 * Only the {@code OnSale} state accepts bookings.
 */
sealed interface SaleStatus permits Announced, OnSale, SoldOut, Cancelled {
    default boolean isSelling() { return this instanceof OnSale; }
}
record Announced(int opensOn) implements SaleStatus {}
record OnSale(int openedOn) implements SaleStatus {}
record SoldOut(int closedOn) implements SaleStatus {}
record Cancelled(String reason) implements SaleStatus {}

/** Seating category; turns the event's base price into the category's list price. */
sealed interface Category permits Standing, Seated, Lounge {
    Price listed(Price base);
}
record Standing() implements Category { public Price listed(Price base) { return base; } }
/** A seat in a numbered row: each row closer to the stage than row 10 adds 1.20 per seat. */
record Seated(int row) implements Category {
    static final int FRONT_ROWS = 10;
    static final int CENTS_PER_ROW = 120;
    public Price listed(Price base) { return base.plus(new Price(CENTS_PER_ROW).times(Math.max(FRONT_ROWS - row, 0))); }
}
/** Lounge access: base price plus 80 percent, plus 4.50 for each included voucher. */
record Lounge(int vouchers) implements Category {
    static final int LOUNGE_PERCENT = 80;
    static final int CENTS_PER_VOUCHER = 450;
    public Price listed(Price base) { return base.surchargedBy(LOUNGE_PERCENT).plus(new Price(CENTS_PER_VOUCHER).times(vouchers)); }
}

/** Dynamic pricing applied to a list price, based on demand or on how early the customer books. */
sealed interface PriceRule permits EarlyBird, Demand {
    Price adjusted(Price listPrice, Allotment allotment, int daysAhead);
}
// Rewards booking at least minDaysAhead days before the performance with a percentage discount.
record EarlyBird(int minDaysAhead, int discount) implements PriceRule {
    public Price adjusted(Price listPrice, Allotment allotment, int daysAhead) { return daysAhead >= minDaysAhead ? listPrice.reducedBy(discount) : listPrice; }
}
/**
 * Surge pricing: every full 10 occupancy points above the threshold adds stepPercent.
 * The result is rounded up to 50 cents and never exceeds the ceiling.
 */
record Demand(int threshold, int stepPercent, Price ceiling) implements PriceRule {
    static final int POINTS_PER_STEP = 10;
    static final int ROUNDING_CENTS = 50;
    public Price adjusted(Price listPrice, Allotment allotment, int daysAhead) {
        int steps = Math.max(allotment.occupancy() - threshold, 0) / POINTS_PER_STEP;
        return listPrice.surchargedBy(steps * stepPercent).roundedUp(ROUNDING_CENTS).atMost(ceiling);
    }
}

/** A percentage discount on the ticket amount, valid only for orders of at least minSeats seats. */
record PromoCode(String code, int percent, int minSeats) {
    boolean appliesTo(int seats) { return seats >= minSeats; }
    Price discounted(Price tickets, int seats) { return appliesTo(seats) ? tickets.reducedBy(percent) : tickets; }
}

/** One order request: how many seats in which category, placed how many days before the performance. */
record Booking(Category category, int seats, int daysAhead) {}

/**
 * Prices orders for one performance from its base price and its pricing rule.
 * Every order pays a service fee of 1.50 per seat, capped at 6.00 per order.
 */
record BoxOffice(Price basePrice, PriceRule rule) {
    static final int FEE_CENTS = 150;
    static final int FEE_CAP_CENTS = 600;
    // Category surcharge first, then the dynamic rule on top of the list price.
    Price unitPrice(Booking booking, Allotment allotment) {
        return rule.adjusted(booking.category().listed(basePrice), allotment, booking.daysAhead());
    }
    Price serviceFee(int seats) { return new Price(FEE_CENTS).times(seats).atMost(new Price(FEE_CAP_CENTS)); }
    Price orderTotal(Booking booking, Allotment allotment) {
        return unitPrice(booking, allotment).times(booking.seats()).plus(serviceFee(booking.seats()));
    }
    // The promo discount reduces only the tickets; the service fee is always charged in full.
    Price promoTotal(Booking booking, Allotment allotment, PromoCode promo) {
        Price tickets = unitPrice(booking, allotment).times(booking.seats());
        return promo.discounted(tickets, booking.seats()).plus(serviceFee(booking.seats()));
    }
    // Sum of all order totals including fees, all priced against the same allotment snapshot.
    Price nightRevenue(List<Booking> bookings, Allotment allotment) {
        return bookings.stream().map(booking -> orderTotal(booking, allotment)).reduce(new Price(0), Price::plus);
    }
}

/** State transitions of a sale. Each method returns the new state and leaves invalid transitions unchanged. */
final class SaleDesk {
    // An announced sale opens once its opening day has been reached.
    static SaleStatus opened(SaleStatus status, int today) {
        return switch (status) {
            case Announced announced when announced.opensOn() <= today -> new OnSale(today);
            default -> status;
        };
    }
    static SaleStatus closedIfFull(SaleStatus status, Allotment allotment, int today) { return status.isSelling() && allotment.free() == 0 ? new SoldOut(today) : status; }
    // An existing cancellation is kept, so the original reason is not overwritten.
    static SaleStatus cancelled(SaleStatus status, String reason) { return status instanceof Cancelled ? status : new Cancelled(reason); }
    // Sells seats only while on sale and only if enough seats are free; otherwise nothing is booked.
    static Allotment booked(Allotment allotment, SaleStatus status, int seats) { return status.isSelling() && allotment.covers(seats) ? allotment.withSold(seats) : allotment; }
}
