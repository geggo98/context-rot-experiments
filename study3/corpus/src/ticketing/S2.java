import java.util.List;
import java.util.Map;

// phase: 0 announced, 1 selling, 2 exhausted, 3 cancelled
record BoxOffice(int basePrice, Map<String, Object> rule) {
    int orderTotal(Map<String, Object> booking, Map<String, Object> allotment, Map<String, Object> promo, boolean hasPromo) {
        Map<String, Object> category = (Map<String, Object>) booking.get("category");
        int seats = (int) booking.get("seats");
        int daysAhead = (int) booking.get("daysAhead");
        int listPrice = basePrice;
        if (category.get("kind").equals("seated")) {
            listPrice = listPrice + 120 * Math.max(10 - (int) category.get("row"), 0);
        } else if (category.get("kind").equals("lounge")) {
            listPrice = listPrice + listPrice * 80 / 100 + 450 * (int) category.get("vouchers");
        }
        int unit;
        if (rule.get("kind").equals("earlyBird")) {
            if (daysAhead >= (int) rule.get("minDaysAhead")) {
                unit = listPrice - listPrice * (int) rule.get("discount") / 100;
            } else {
                unit = listPrice;
            }
        } else {
            int occupancy = ((int) allotment.get("sold") + (int) allotment.get("reserved")) * 100 / (int) allotment.get("capacity");
            int steps = Math.max(occupancy - (int) rule.get("threshold"), 0) / 10;
            unit = listPrice + listPrice * (steps * (int) rule.get("stepPercent")) / 100;
            unit = (unit + 49) / 50 * 50;
            if (unit > (int) rule.get("ceiling")) {
                unit = (int) rule.get("ceiling");
            }
        }
        int total = unit * seats;
        if (hasPromo && seats >= (int) promo.get("minSeats")) {
            total = total - total * (int) promo.get("percent") / 100;
        }
        int fee = 150 * seats;
        if (fee > 600) {
            fee = 600;
        }
        return total + fee;
    }
    int nightRevenue(List<Map<String, Object>> bookings, Map<String, Object> allotment) {
        int totalRevenue = 0;
        for (Map<String, Object> booking : bookings) {
            Map<String, Object> category = (Map<String, Object>) booking.get("category");
            int seats = (int) booking.get("seats");
            int daysAhead = (int) booking.get("daysAhead");
            int listPrice = basePrice;
            if (category.get("kind").equals("seated")) {
                listPrice = listPrice + 120 * Math.max(10 - (int) category.get("row"), 0);
            } else if (category.get("kind").equals("lounge")) {
                listPrice = listPrice + listPrice * 80 / 100 + 450 * (int) category.get("vouchers");
            }
            int unit;
            if (rule.get("kind").equals("earlyBird")) {
                if (daysAhead >= (int) rule.get("minDaysAhead")) {
                    unit = listPrice - listPrice * (int) rule.get("discount") / 100;
                } else {
                    unit = listPrice;
                }
            } else {
                int occupancy = ((int) allotment.get("sold") + (int) allotment.get("reserved")) * 100 / (int) allotment.get("capacity");
                int steps = Math.max(occupancy - (int) rule.get("threshold"), 0) / 10;
                unit = listPrice + listPrice * (steps * (int) rule.get("stepPercent")) / 100;
                unit = (unit + 49) / 50 * 50;
                if (unit > (int) rule.get("ceiling")) {
                    unit = (int) rule.get("ceiling");
                }
            }
            int fee = 150 * seats;
            if (fee > 600) {
                fee = 600;
            }
            totalRevenue = totalRevenue + unit * seats + fee;
        }
        return totalRevenue;
    }
}

final class SaleStatus {
    static boolean isSelling(Map<String, Object> status) { return (int) status.get("phase") == 1; }
}

final class SaleDesk {
    static Map<String, Object> advance(Map<String, Object> status, Map<String, Object> allotment, int today, String reason, boolean cancelling, boolean closing) {
        if (cancelling) {
            if ((int) status.get("phase") == 3) {
                return status;
            }
            return Map.of("phase", 3, "reason", reason);
        }
        if (closing) {
            if ((int) status.get("phase") == 1 && (int) allotment.get("capacity") - (int) allotment.get("sold") - (int) allotment.get("reserved") == 0) {
                return Map.of("phase", 2, "closedOn", today);
            }
            return status;
        }
        if ((int) status.get("phase") == 0 && (int) status.get("opensOn") <= today) {
            return Map.of("phase", 1, "openedOn", today);
        }
        return status;
    }
    static Map<String, Object> changed(Map<String, Object> allotment, Map<String, Object> status, int seats, boolean releasing) {
        if (releasing) {
            return Map.of("capacity", allotment.get("capacity"), "sold", allotment.get("sold"), "reserved", Math.max((int) allotment.get("reserved") - seats, 0));
        }
        if ((int) status.get("phase") == 1 && seats <= (int) allotment.get("capacity") - (int) allotment.get("sold") - (int) allotment.get("reserved")) {
            return Map.of("capacity", allotment.get("capacity"), "sold", (int) allotment.get("sold") + seats, "reserved", allotment.get("reserved"));
        }
        return allotment;
    }
}
//---HARNESS---
class Harness {
    static void hshow(Map<String, Object> hx) { System.out.println(hx.get("phase") + " " + SaleStatus.isSelling(hx)); }
    static Map<String, Object> hb(Map<String, Object> hc, int hs, int hd) { return Map.of("category", hc, "seats", hs, "daysAhead", hd); }
    static Map<String, Object> hallot(int hc, int hs, int hr) { return Map.of("capacity", hc, "sold", hs, "reserved", hr); }
    static int hfree(Map<String, Object> ha) { return (int) ha.get("capacity") - (int) ha.get("sold") - (int) ha.get("reserved"); }
    public static void main(String[] args) {
        BoxOffice hearly = new BoxOffice(4000, Map.of("kind", "earlyBird", "minDaysAhead", 30, "discount", 15));
        BoxOffice hsurge = new BoxOffice(4000, Map.of("kind", "demand", "threshold", 50, "stepPercent", 5, "ceiling", 9000));
        Map<String, Object> hstand = Map.of("kind", "standing"), hfront = Map.of("kind", "seated", "row", 3), hback = Map.of("kind", "seated", "row", 14), hvip = Map.of("kind", "lounge", "vouchers", 2);
        Map<String, Object> hquiet = hallot(500, 100, 20), hbusy = hallot(500, 430, 40), hlast = hallot(10, 8, 2);
        Map<String, Object> hpromo = Map.of("code", "ABC", "percent", 10, "minSeats", 4);
        System.out.println(hearly.orderTotal(hb(hstand, 2, 45), hquiet, null, false));
        System.out.println(hearly.orderTotal(hb(hfront, 2, 10), hquiet, null, false));
        System.out.println(hearly.orderTotal(hb(hback, 1, 45), hquiet, null, false));
        System.out.println(hearly.orderTotal(hb(hvip, 3, 30), hquiet, null, false));
        System.out.println(hsurge.orderTotal(hb(hstand, 2, 5), hquiet, null, false));
        System.out.println(hsurge.orderTotal(hb(hfront, 2, 5), hbusy, null, false));
        System.out.println(hsurge.orderTotal(hb(hvip, 6, 5), hbusy, null, false));
        System.out.println(hearly.orderTotal(hb(hfront, 4, 45), hquiet, hpromo, true));
        System.out.println(hearly.orderTotal(hb(hfront, 2, 45), hquiet, hpromo, true));
        System.out.println(hsurge.orderTotal(hb(hvip, 5, 1), hbusy, hpromo, true));
        List<Map<String, Object>> hbookings = List.of(hb(hstand, 2, 45), hb(hfront, 3, 20), hb(hvip, 5, 1));
        System.out.println(hearly.nightRevenue(hbookings, hquiet));
        System.out.println(hsurge.nightRevenue(hbookings, hbusy));
        hshow(SaleDesk.advance(Map.of("phase", 0, "opensOn", 10), null, 12, null, false, false));
        hshow(SaleDesk.advance(Map.of("phase", 0, "opensOn", 20), null, 12, null, false, false));
        hshow(SaleDesk.advance(Map.of("phase", 1, "openedOn", 3), null, 12, null, false, false));
        hshow(SaleDesk.advance(Map.of("phase", 1, "openedOn", 3), hlast, 12, null, false, true));
        hshow(SaleDesk.advance(Map.of("phase", 1, "openedOn", 3), hquiet, 12, null, false, true));
        hshow(SaleDesk.advance(Map.of("phase", 0, "opensOn", 10), hlast, 12, null, false, true));
        hshow(SaleDesk.advance(Map.of("phase", 1, "openedOn", 3), null, 0, "XYZ", true, false));
        hshow(SaleDesk.advance(Map.of("phase", 3, "reason", "ABC"), null, 0, "XYZ", true, false));
        System.out.println(hfree(SaleDesk.changed(hquiet, Map.of("phase", 1, "openedOn", 3), 5, false)));
        System.out.println(hfree(SaleDesk.changed(hquiet, Map.of("phase", 0, "opensOn", 10), 5, false)));
        System.out.println(hfree(SaleDesk.changed(hlast, Map.of("phase", 1, "openedOn", 3), 1, false)));
        System.out.println(hfree(SaleDesk.changed(hquiet, null, 5, true)));
        System.out.println(hfree(SaleDesk.changed(hquiet, null, 100, true)));
    }
}
