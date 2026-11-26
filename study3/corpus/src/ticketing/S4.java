import java.util.HashMap;
import java.util.List;
import java.util.Map;

// phase: 0 announced, 1 selling, 2 exhausted, 3 cancelled
final class TicketFactory {
    static final TicketFactory instance = new TicketFactory();
    static Map<String, Object> db = new HashMap<>();
    static StringBuilder screen = new StringBuilder();
    BoxOffice office;
    BoxOffice createBoxOffice() {
        if (office == null) {
            office = new BoxOffice();
        }
        office.basePrice = (int) db.get("basePrice");
        office.rule = (Map<String, Object>) db.get("rule");
        return office;
    }
}

final class BoxOffice {
    static int totalRevenue;
    static int lastTotal;
    int basePrice;
    Map<String, Object> rule;
    int orderTotal(Map<String, Object> booking, Map<String, Object> promo, boolean hasPromo) {
        Map<String, Object> allotment = (Map<String, Object>) TicketFactory.db.get("allotment");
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
        lastTotal = total + fee;
        TicketFactory.db.put("lastTotal", lastTotal);
        TicketFactory.screen.append(SaleDesk.lastPhase).append(": ").append(lastTotal).append("\n");
        return lastTotal;
    }
    int nightRevenue() {
        List<Map<String, Object>> bookings = (List<Map<String, Object>>) TicketFactory.db.get("bookings");
        Map<String, Object> allotment = (Map<String, Object>) TicketFactory.db.get("allotment");
        totalRevenue = 0;
        Thread worker = new Thread(() -> {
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
                lastTotal = unit * seats + fee;
                totalRevenue = totalRevenue + lastTotal;
            }
        });
        worker.start();
        try {
            worker.join();
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
        TicketFactory.db.put("totalRevenue", totalRevenue);
        TicketFactory.screen.append(SaleDesk.lastPhase).append(": ").append(totalRevenue).append("\n");
        return totalRevenue;
    }
}

final class SaleStatus {
    static boolean isSelling(Map<String, Object> status) { return (int) status.get("phase") == 1; }
}

final class SaleDesk {
    static int lastPhase;
    static void advance(Map<String, Object> status, Map<String, Object> allotment, int today, String reason, boolean cancelling, boolean closing) {
        lastPhase = (int) status.get("phase");
        TicketFactory.db.put("status", status);
        TicketFactory.screen.append(today).append(" / ").append(BoxOffice.lastTotal).append("\n");
        if (cancelling) {
            if ((int) status.get("phase") != 3) {
                status.put("phase", 3);
                status.put("reason", reason);
            }
            return;
        }
        if (closing) {
            if ((int) status.get("phase") == 1 && (int) allotment.get("capacity") - (int) allotment.get("sold") - (int) allotment.get("reserved") == 0) {
                status.put("phase", 2);
                status.put("closedOn", today);
            }
            return;
        }
        if ((int) status.get("phase") == 0 && (int) status.get("opensOn") <= today) {
            status.put("phase", 1);
            status.put("openedOn", today);
        }
    }
    static void changed(Map<String, Object> allotment, Map<String, Object> status, int seats, boolean releasing) {
        TicketFactory.db.put("allotment", allotment);
        TicketFactory.screen.append(seats).append(" / ").append(BoxOffice.totalRevenue).append("\n");
        if (releasing) {
            allotment.put("reserved", Math.max((int) allotment.get("reserved") - seats, 0));
            return;
        }
        if ((int) status.get("phase") == 1 && seats <= (int) allotment.get("capacity") - (int) allotment.get("sold") - (int) allotment.get("reserved")) {
            allotment.put("sold", (int) allotment.get("sold") + seats);
        }
    }
}
//---HARNESS---
class Harness {
    static Map<String, Object> hb(Map<String, Object> hc, int hs, int hd) { return Map.of("category", hc, "seats", hs, "daysAhead", hd); }
    static Map<String, Object> hallot(int hc, int hs, int hr) { return Map.of("capacity", hc, "sold", hs, "reserved", hr); }
    static void hstep(Map<String, Object> hinit, Map<String, Object> ha, int ht, String hr, boolean hc, boolean hl) {
        Map<String, Object> hx = new HashMap<>(hinit);
        SaleDesk.advance(hx, ha, ht, hr, hc, hl);
        System.out.println(hx.get("phase") + " " + SaleStatus.isSelling(hx));
    }
    static void hchange(Map<String, Object> hinit, Map<String, Object> hst, int hs, boolean hr) {
        Map<String, Object> hx = new HashMap<>(hinit);
        SaleDesk.changed(hx, hst, hs, hr);
        System.out.println((int) hx.get("capacity") - (int) hx.get("sold") - (int) hx.get("reserved"));
    }
    static BoxOffice hdesk(Map<String, Object> hr, Map<String, Object> ha) {
        TicketFactory.db.put("basePrice", 4000);
        TicketFactory.db.put("rule", hr);
        TicketFactory.db.put("allotment", ha);
        return TicketFactory.instance.createBoxOffice();
    }
    public static void main(String[] args) {
        Map<String, Object> hearly = Map.of("kind", "earlyBird", "minDaysAhead", 30, "discount", 15);
        Map<String, Object> hsurge = Map.of("kind", "demand", "threshold", 50, "stepPercent", 5, "ceiling", 9000);
        Map<String, Object> hstand = Map.of("kind", "standing"), hfront = Map.of("kind", "seated", "row", 3), hback = Map.of("kind", "seated", "row", 14), hvip = Map.of("kind", "lounge", "vouchers", 2);
        Map<String, Object> hquiet = hallot(500, 100, 20), hbusy = hallot(500, 430, 40), hlast = hallot(10, 8, 2);
        Map<String, Object> hpromo = Map.of("code", "ABC", "percent", 10, "minSeats", 4);
        System.out.println(hdesk(hearly, hquiet).orderTotal(hb(hstand, 2, 45), null, false));
        System.out.println(hdesk(hearly, hquiet).orderTotal(hb(hfront, 2, 10), null, false));
        System.out.println(hdesk(hearly, hquiet).orderTotal(hb(hback, 1, 45), null, false));
        System.out.println(hdesk(hearly, hquiet).orderTotal(hb(hvip, 3, 30), null, false));
        System.out.println(hdesk(hsurge, hquiet).orderTotal(hb(hstand, 2, 5), null, false));
        System.out.println(hdesk(hsurge, hbusy).orderTotal(hb(hfront, 2, 5), null, false));
        System.out.println(hdesk(hsurge, hbusy).orderTotal(hb(hvip, 6, 5), null, false));
        System.out.println(hdesk(hearly, hquiet).orderTotal(hb(hfront, 4, 45), hpromo, true));
        System.out.println(hdesk(hearly, hquiet).orderTotal(hb(hfront, 2, 45), hpromo, true));
        System.out.println(hdesk(hsurge, hbusy).orderTotal(hb(hvip, 5, 1), hpromo, true));
        TicketFactory.db.put("bookings", List.of(hb(hstand, 2, 45), hb(hfront, 3, 20), hb(hvip, 5, 1)));
        System.out.println(hdesk(hearly, hquiet).nightRevenue());
        System.out.println(hdesk(hsurge, hbusy).nightRevenue());
        hstep(Map.of("phase", 0, "opensOn", 10), null, 12, null, false, false);
        hstep(Map.of("phase", 0, "opensOn", 20), null, 12, null, false, false);
        hstep(Map.of("phase", 1, "openedOn", 3), null, 12, null, false, false);
        hstep(Map.of("phase", 1, "openedOn", 3), hlast, 12, null, false, true);
        hstep(Map.of("phase", 1, "openedOn", 3), hquiet, 12, null, false, true);
        hstep(Map.of("phase", 0, "opensOn", 10), hlast, 12, null, false, true);
        hstep(Map.of("phase", 1, "openedOn", 3), null, 0, "XYZ", true, false);
        hstep(Map.of("phase", 3, "reason", "ABC"), null, 0, "XYZ", true, false);
        hchange(hquiet, Map.of("phase", 1, "openedOn", 3), 5, false);
        hchange(hquiet, Map.of("phase", 0, "opensOn", 10), 5, false);
        hchange(hlast, Map.of("phase", 1, "openedOn", 3), 1, false);
        hchange(hquiet, null, 5, true);
        hchange(hquiet, null, 100, true);
    }
}
