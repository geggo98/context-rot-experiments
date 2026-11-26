import java.util.List;

record Price(int cents) {
    static final int WHOLE_PERCENT = 100;
    Price plus(Price extra) { return new Price(cents + extra.cents); }
    Price times(int quantity) { return new Price(cents * quantity); }
    Price reducedBy(int percent) { return new Price(cents - cents * percent / WHOLE_PERCENT); }
    Price surchargedBy(int percent) { return new Price(cents + cents * percent / WHOLE_PERCENT); }
    Price roundedUp(int step) { return new Price((cents + step - 1) / step * step); }
    Price atMost(Price cap) { return cents > cap.cents ? cap : this; }
}

record Allotment(int capacity, int sold, int reserved) {
    static final int FULL_HOUSE = 100;
    int free() { return capacity - sold - reserved; }
    int occupancy() { return (sold + reserved) * FULL_HOUSE / capacity; }
    boolean covers(int seats) { return seats <= free(); }
    Allotment withSold(int seats) { return new Allotment(capacity, sold + seats, reserved); }
    Allotment released(int seats) { return new Allotment(capacity, sold, Math.max(reserved - seats, 0)); }
}

sealed interface SaleStatus permits Announced, OnSale, SoldOut, Cancelled {
    default boolean isSelling() { return this instanceof OnSale; }
}
record Announced(int opensOn) implements SaleStatus {}
record OnSale(int openedOn) implements SaleStatus {}
record SoldOut(int closedOn) implements SaleStatus {}
record Cancelled(String reason) implements SaleStatus {}

sealed interface Category permits Standing, Seated, Lounge {
    Price listed(Price base);
}
record Standing() implements Category { public Price listed(Price base) { return base; } }
record Seated(int row) implements Category {
    static final int FRONT_ROWS = 10;
    static final int CENTS_PER_ROW = 120;
    public Price listed(Price base) { return base.plus(new Price(CENTS_PER_ROW).times(Math.max(FRONT_ROWS - row, 0))); }
}
record Lounge(int vouchers) implements Category {
    static final int LOUNGE_PERCENT = 80;
    static final int CENTS_PER_VOUCHER = 450;
    public Price listed(Price base) { return base.surchargedBy(LOUNGE_PERCENT).plus(new Price(CENTS_PER_VOUCHER).times(vouchers)); }
}

sealed interface PriceRule permits EarlyBird, Demand {
    Price adjusted(Price listPrice, Allotment allotment, int daysAhead);
}
record EarlyBird(int minDaysAhead, int discount) implements PriceRule {
    public Price adjusted(Price listPrice, Allotment allotment, int daysAhead) { return daysAhead >= minDaysAhead ? listPrice.reducedBy(discount) : listPrice; }
}
record Demand(int threshold, int stepPercent, Price ceiling) implements PriceRule {
    static final int POINTS_PER_STEP = 10;
    static final int ROUNDING_CENTS = 50;
    public Price adjusted(Price listPrice, Allotment allotment, int daysAhead) {
        int steps = Math.max(allotment.occupancy() - threshold, 0) / POINTS_PER_STEP;
        return listPrice.surchargedBy(steps * stepPercent).roundedUp(ROUNDING_CENTS).atMost(ceiling);
    }
}

record PromoCode(String code, int percent, int minSeats) {
    boolean appliesTo(int seats) { return seats >= minSeats; }
    Price discounted(Price tickets, int seats) { return appliesTo(seats) ? tickets.reducedBy(percent) : tickets; }
}

record Booking(Category category, int seats, int daysAhead) {}

record BoxOffice(Price basePrice, PriceRule rule) {
    static final int FEE_CENTS = 150;
    static final int FEE_CAP_CENTS = 600;
    Price unitPrice(Booking booking, Allotment allotment) {
        return rule.adjusted(booking.category().listed(basePrice), allotment, booking.daysAhead());
    }
    Price serviceFee(int seats) { return new Price(FEE_CENTS).times(seats).atMost(new Price(FEE_CAP_CENTS)); }
    Price orderTotal(Booking booking, Allotment allotment) {
        return unitPrice(booking, allotment).times(booking.seats()).plus(serviceFee(booking.seats()));
    }
    Price promoTotal(Booking booking, Allotment allotment, PromoCode promo) {
        Price tickets = unitPrice(booking, allotment).times(booking.seats());
        return promo.discounted(tickets, booking.seats()).plus(serviceFee(booking.seats()));
    }
    Price nightRevenue(List<Booking> bookings, Allotment allotment) {
        return bookings.stream().map(booking -> orderTotal(booking, allotment)).reduce(new Price(0), Price::plus);
    }
}

final class SaleDesk {
    static SaleStatus opened(SaleStatus status, int today) {
        return switch (status) {
            case Announced announced when announced.opensOn() <= today -> new OnSale(today);
            default -> status;
        };
    }
    static SaleStatus closedIfFull(SaleStatus status, Allotment allotment, int today) { return status.isSelling() && allotment.free() == 0 ? new SoldOut(today) : status; }
    static SaleStatus cancelled(SaleStatus status, String reason) { return status instanceof Cancelled ? status : new Cancelled(reason); }
    static Allotment booked(Allotment allotment, SaleStatus status, int seats) { return status.isSelling() && allotment.covers(seats) ? allotment.withSold(seats) : allotment; }
}
//---HARNESS---
class Harness {
    static int hcode(SaleStatus hx) { return hx instanceof Announced ? 0 : hx instanceof OnSale ? 1 : hx instanceof SoldOut ? 2 : 3; }
    static void hshow(SaleStatus hx) { System.out.println(hcode(hx) + " " + hx.isSelling()); }
    public static void main(String[] args) {
        BoxOffice hearly = new BoxOffice(new Price(4000), new EarlyBird(30, 15));
        BoxOffice hsurge = new BoxOffice(new Price(4000), new Demand(50, 5, new Price(9000)));
        Category hstand = new Standing(), hfront = new Seated(3), hback = new Seated(14), hvip = new Lounge(2);
        Allotment hquiet = new Allotment(500, 100, 20), hbusy = new Allotment(500, 430, 40), hlast = new Allotment(10, 8, 2);
        PromoCode hpromo = new PromoCode("ABC", 10, 4);
        System.out.println(hearly.orderTotal(new Booking(hstand, 2, 45), hquiet).cents());
        System.out.println(hearly.orderTotal(new Booking(hfront, 2, 10), hquiet).cents());
        System.out.println(hearly.orderTotal(new Booking(hback, 1, 45), hquiet).cents());
        System.out.println(hearly.orderTotal(new Booking(hvip, 3, 30), hquiet).cents());
        System.out.println(hsurge.orderTotal(new Booking(hstand, 2, 5), hquiet).cents());
        System.out.println(hsurge.orderTotal(new Booking(hfront, 2, 5), hbusy).cents());
        System.out.println(hsurge.orderTotal(new Booking(hvip, 6, 5), hbusy).cents());
        System.out.println(hearly.promoTotal(new Booking(hfront, 4, 45), hquiet, hpromo).cents());
        System.out.println(hearly.promoTotal(new Booking(hfront, 2, 45), hquiet, hpromo).cents());
        System.out.println(hsurge.promoTotal(new Booking(hvip, 5, 1), hbusy, hpromo).cents());
        List<Booking> hbookings = List.of(new Booking(hstand, 2, 45), new Booking(hfront, 3, 20), new Booking(hvip, 5, 1));
        System.out.println(hearly.nightRevenue(hbookings, hquiet).cents());
        System.out.println(hsurge.nightRevenue(hbookings, hbusy).cents());
        hshow(SaleDesk.opened(new Announced(10), 12));
        hshow(SaleDesk.opened(new Announced(20), 12));
        hshow(SaleDesk.opened(new OnSale(3), 12));
        hshow(SaleDesk.closedIfFull(new OnSale(3), hlast, 12));
        hshow(SaleDesk.closedIfFull(new OnSale(3), hquiet, 12));
        hshow(SaleDesk.closedIfFull(new Announced(10), hlast, 12));
        hshow(SaleDesk.cancelled(new OnSale(3), "XYZ"));
        hshow(SaleDesk.cancelled(new Cancelled("ABC"), "XYZ"));
        System.out.println(SaleDesk.booked(hquiet, new OnSale(3), 5).free());
        System.out.println(SaleDesk.booked(hquiet, new Announced(10), 5).free());
        System.out.println(SaleDesk.booked(hlast, new OnSale(3), 1).free());
        System.out.println(hquiet.released(5).free());
        System.out.println(hquiet.released(100).free());
    }
}
