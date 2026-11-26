import java.util.List;
import java.util.Map;

// phase: 0 announced, 1 selling, 2 exhausted, 3 cancelled
final class Price {
    static final int WHOLE_PERCENT = 100;
    static int plus(int cents, int extra) { return cents + extra; }
    static int times(int cents, int quantity) { return cents * quantity; }
    static int reducedBy(int cents, int percent) { return cents - cents * percent / WHOLE_PERCENT; }
    static int surchargedBy(int cents, int percent) { return cents + cents * percent / WHOLE_PERCENT; }
    static int roundedUp(int cents, int step) { return (cents + step - 1) / step * step; }
    static int atMost(int cents, int cap) { return cents > cap ? cap : cents; }
}

final class Allotment {
    static final int FULL_HOUSE = 100;
    static int free(Map<String, Object> allotment) { return (int) allotment.get("capacity") - (int) allotment.get("sold") - (int) allotment.get("reserved"); }
    static int occupancy(Map<String, Object> allotment) { return ((int) allotment.get("sold") + (int) allotment.get("reserved")) * FULL_HOUSE / (int) allotment.get("capacity"); }
    static boolean covers(Map<String, Object> allotment, int seats) { return seats <= free(allotment); }
    static Map<String, Object> withSold(Map<String, Object> allotment, int seats) {
        return Map.of("capacity", allotment.get("capacity"), "sold", (int) allotment.get("sold") + seats, "reserved", allotment.get("reserved"));
    }
    static Map<String, Object> released(Map<String, Object> allotment, int seats) {
        return Map.of("capacity", allotment.get("capacity"), "sold", allotment.get("sold"), "reserved", Math.max((int) allotment.get("reserved") - seats, 0));
    }
}

final class SaleStatus {
    static boolean isSelling(Map<String, Object> status) { return (int) status.get("phase") == 1; }
}

final class Category {
    static int listed(Map<String, Object> category, int base) {
        return switch ((String) category.get("kind")) {
            case "seated" -> Seated.listed(category, base);
            case "lounge" -> Lounge.listed(category, base);
            default -> base;
        };
    }
}
final class Seated {
    static final int FRONT_ROWS = 10;
    static final int CENTS_PER_ROW = 120;
    static int listed(Map<String, Object> category, int base) {
        return Price.plus(base, Price.times(CENTS_PER_ROW, Math.max(FRONT_ROWS - (int) category.get("row"), 0)));
    }
}
final class Lounge {
    static final int LOUNGE_PERCENT = 80;
    static final int CENTS_PER_VOUCHER = 450;
    static int listed(Map<String, Object> category, int base) {
        return Price.plus(Price.surchargedBy(base, LOUNGE_PERCENT), Price.times(CENTS_PER_VOUCHER, (int) category.get("vouchers")));
    }
}

final class PriceRule {
    static int adjusted(Map<String, Object> rule, int listPrice, Map<String, Object> allotment, int daysAhead) {
        return rule.get("kind").equals("earlyBird") ? EarlyBird.adjusted(rule, listPrice, allotment, daysAhead) : Demand.adjusted(rule, listPrice, allotment, daysAhead);
    }
}
final class EarlyBird {
    static int adjusted(Map<String, Object> rule, int listPrice, Map<String, Object> allotment, int daysAhead) {
        return daysAhead >= (int) rule.get("minDaysAhead") ? Price.reducedBy(listPrice, (int) rule.get("discount")) : listPrice;
    }
}
final class Demand {
    static final int POINTS_PER_STEP = 10;
    static final int ROUNDING_CENTS = 50;
    static int adjusted(Map<String, Object> rule, int listPrice, Map<String, Object> allotment, int daysAhead) {
        int steps = Math.max(Allotment.occupancy(allotment) - (int) rule.get("threshold"), 0) / POINTS_PER_STEP;
        return Price.atMost(Price.roundedUp(Price.surchargedBy(listPrice, steps * (int) rule.get("stepPercent")), ROUNDING_CENTS), (int) rule.get("ceiling"));
    }
}

final class PromoCode {
    static boolean appliesTo(Map<String, Object> promo, int seats) { return seats >= (int) promo.get("minSeats"); }
    static int discounted(Map<String, Object> promo, int tickets, int seats) { return appliesTo(promo, seats) ? Price.reducedBy(tickets, (int) promo.get("percent")) : tickets; }
}

record BoxOffice(int basePrice, Map<String, Object> rule) {
    static final int FEE_CENTS = 150;
    static final int FEE_CAP_CENTS = 600;
    int unitPrice(Map<String, Object> booking, Map<String, Object> allotment) {
        return PriceRule.adjusted(rule, Category.listed((Map<String, Object>) booking.get("category"), basePrice), allotment, (int) booking.get("daysAhead"));
    }
    int serviceFee(int seats) { return Price.atMost(Price.times(FEE_CENTS, seats), FEE_CAP_CENTS); }
    int orderTotal(Map<String, Object> booking, Map<String, Object> allotment) {
        return Price.plus(Price.times(unitPrice(booking, allotment), (int) booking.get("seats")), serviceFee((int) booking.get("seats")));
    }
    int promoTotal(Map<String, Object> booking, Map<String, Object> allotment, Map<String, Object> promo) {
        int tickets = Price.times(unitPrice(booking, allotment), (int) booking.get("seats"));
        return Price.plus(PromoCode.discounted(promo, tickets, (int) booking.get("seats")), serviceFee((int) booking.get("seats")));
    }
    int nightRevenue(List<Map<String, Object>> bookings, Map<String, Object> allotment) {
        return bookings.stream().map(booking -> orderTotal(booking, allotment)).reduce(0, Price::plus);
    }
}

final class SaleDesk {
    static Map<String, Object> opened(Map<String, Object> status, int today) {
        return switch ((int) status.get("phase")) {
            case 0 -> (int) status.get("opensOn") <= today ? Map.of("phase", 1, "openedOn", today) : status;
            default -> status;
        };
    }
    static Map<String, Object> closedIfFull(Map<String, Object> status, Map<String, Object> allotment, int today) {
        return SaleStatus.isSelling(status) && Allotment.free(allotment) == 0 ? Map.of("phase", 2, "closedOn", today) : status;
    }
    static Map<String, Object> cancelled(Map<String, Object> status, String reason) { return (int) status.get("phase") == 3 ? status : Map.of("phase", 3, "reason", reason); }
    static Map<String, Object> booked(Map<String, Object> allotment, Map<String, Object> status, int seats) {
        return SaleStatus.isSelling(status) && Allotment.covers(allotment, seats) ? Allotment.withSold(allotment, seats) : allotment;
    }
}
//---HARNESS---
class Harness {
    static void hshow(Map<String, Object> hx) { System.out.println(hx.get("phase") + " " + SaleStatus.isSelling(hx)); }
    static Map<String, Object> hb(Map<String, Object> hc, int hs, int hd) { return Map.of("category", hc, "seats", hs, "daysAhead", hd); }
    static Map<String, Object> hallot(int hc, int hs, int hr) { return Map.of("capacity", hc, "sold", hs, "reserved", hr); }
    public static void main(String[] args) {
        BoxOffice hearly = new BoxOffice(4000, Map.of("kind", "earlyBird", "minDaysAhead", 30, "discount", 15));
        BoxOffice hsurge = new BoxOffice(4000, Map.of("kind", "demand", "threshold", 50, "stepPercent", 5, "ceiling", 9000));
        Map<String, Object> hstand = Map.of("kind", "standing"), hfront = Map.of("kind", "seated", "row", 3), hback = Map.of("kind", "seated", "row", 14), hvip = Map.of("kind", "lounge", "vouchers", 2);
        Map<String, Object> hquiet = hallot(500, 100, 20), hbusy = hallot(500, 430, 40), hlast = hallot(10, 8, 2);
        Map<String, Object> hpromo = Map.of("code", "ABC", "percent", 10, "minSeats", 4);
        System.out.println(hearly.orderTotal(hb(hstand, 2, 45), hquiet));
        System.out.println(hearly.orderTotal(hb(hfront, 2, 10), hquiet));
        System.out.println(hearly.orderTotal(hb(hback, 1, 45), hquiet));
        System.out.println(hearly.orderTotal(hb(hvip, 3, 30), hquiet));
        System.out.println(hsurge.orderTotal(hb(hstand, 2, 5), hquiet));
        System.out.println(hsurge.orderTotal(hb(hfront, 2, 5), hbusy));
        System.out.println(hsurge.orderTotal(hb(hvip, 6, 5), hbusy));
        System.out.println(hearly.promoTotal(hb(hfront, 4, 45), hquiet, hpromo));
        System.out.println(hearly.promoTotal(hb(hfront, 2, 45), hquiet, hpromo));
        System.out.println(hsurge.promoTotal(hb(hvip, 5, 1), hbusy, hpromo));
        List<Map<String, Object>> hbookings = List.of(hb(hstand, 2, 45), hb(hfront, 3, 20), hb(hvip, 5, 1));
        System.out.println(hearly.nightRevenue(hbookings, hquiet));
        System.out.println(hsurge.nightRevenue(hbookings, hbusy));
        hshow(SaleDesk.opened(Map.of("phase", 0, "opensOn", 10), 12));
        hshow(SaleDesk.opened(Map.of("phase", 0, "opensOn", 20), 12));
        hshow(SaleDesk.opened(Map.of("phase", 1, "openedOn", 3), 12));
        hshow(SaleDesk.closedIfFull(Map.of("phase", 1, "openedOn", 3), hlast, 12));
        hshow(SaleDesk.closedIfFull(Map.of("phase", 1, "openedOn", 3), hquiet, 12));
        hshow(SaleDesk.closedIfFull(Map.of("phase", 0, "opensOn", 10), hlast, 12));
        hshow(SaleDesk.cancelled(Map.of("phase", 1, "openedOn", 3), "XYZ"));
        hshow(SaleDesk.cancelled(Map.of("phase", 3, "reason", "ABC"), "XYZ"));
        System.out.println(Allotment.free(SaleDesk.booked(hquiet, Map.of("phase", 1, "openedOn", 3), 5)));
        System.out.println(Allotment.free(SaleDesk.booked(hquiet, Map.of("phase", 0, "opensOn", 10), 5)));
        System.out.println(Allotment.free(SaleDesk.booked(hlast, Map.of("phase", 1, "openedOn", 3), 1)));
        System.out.println(Allotment.free(Allotment.released(hquiet, 5)));
        System.out.println(Allotment.free(Allotment.released(hquiet, 100)));
    }
}
