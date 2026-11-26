import java.util.List;
import java.util.Map;

// status code: 0 sufficient, 1 low, 2 quarantined
final class Picking {
    static int pickSeconds(Map<String, Object> article, int picked) {
        int packSize = (int) article.get("packSize");
        int packs = picked / packSize;
        int loose = picked % packSize;
        int seconds = packs * 20 + loose * 6;
        Map<String, Object> handling = (Map<String, Object>) article.get("handling");
        if (handling.get("kind").equals("chilled")) {
            seconds = seconds + seconds / 4 + (int) handling.get("coldZoneSeconds");
        } else if (handling.get("kind").equals("hazardous")) {
            int piecesPerTrip = (int) handling.get("piecesPerTrip");
            seconds = seconds + (picked + piecesPerTrip - 1) / piecesPerTrip * 45;
        }
        return seconds;
    }
    static int totalSeconds(List<Map<String, Object>> lines) {
        int total = 0;
        for (Map<String, Object> line : lines) {
            Map<String, Object> article = (Map<String, Object>) line.get("article");
            int picked = (int) line.get("wanted");
            int packSize = (int) article.get("packSize");
            int packs = picked / packSize;
            int loose = picked % packSize;
            int seconds = packs * 20 + loose * 6;
            Map<String, Object> handling = (Map<String, Object>) article.get("handling");
            if (handling.get("kind").equals("chilled")) {
                seconds = seconds + seconds / 4 + (int) handling.get("coldZoneSeconds");
            } else if (handling.get("kind").equals("hazardous")) {
                int piecesPerTrip = (int) handling.get("piecesPerTrip");
                seconds = seconds + (picked + piecesPerTrip - 1) / piecesPerTrip * 45;
            }
            total = total + seconds;
        }
        return total;
    }
    static int pickable(Map<String, Object> status, Map<String, Object> stock, Map<String, Object> article, int wanted) {
        int available = Math.max((int) stock.get("onHand") - (int) stock.get("reserved"), 0);
        int capped = wanted > available ? available : wanted;
        if ((int) status.get("code") == 0) {
            return capped;
        }
        if ((int) status.get("code") == 1) {
            return capped / (int) article.get("packSize") * (int) article.get("packSize");
        }
        return 0;
    }
}

final class Stock {
    static Map<String, Object> change(Map<String, Object> stock, int units, boolean inbound, boolean shipping) {
        int onHand = (int) stock.get("onHand");
        int reserved = (int) stock.get("reserved");
        if (inbound) {
            onHand = onHand + units;
        } else if (shipping) {
            onHand = Math.max(onHand - units, 0);
            reserved = Math.max(reserved - units, 0);
        } else {
            reserved = reserved + units;
        }
        return Map.of("onHand", onHand, "reserved", reserved);
    }
}

final class StockStatus {
    static boolean isPickable(Map<String, Object> status) { return (int) status.get("code") != 2; }
}

final class StockCheck {
    static Map<String, Object> assess(Map<String, Object> status, Map<String, Object> stock, Map<String, Object> policy, String reason, boolean block, boolean release) {
        if (block) {
            if ((int) status.get("code") == 2) {
                return status;
            }
            return Map.of("code", 2, "reason", reason);
        }
        if (!release && (int) status.get("code") == 2) {
            return status;
        }
        int available = Math.max((int) stock.get("onHand") - (int) stock.get("reserved"), 0);
        int minimum;
        if (policy.get("kind").equals("fixed")) {
            minimum = (int) policy.get("minimumStock");
        } else {
            minimum = (int) policy.get("dailyDemand") * ((int) policy.get("leadDays") + (int) policy.get("safetyDays"));
        }
        int missing = Math.max(minimum - available, 0);
        if (missing > 0) {
            return Map.of("code", 1, "missing", missing);
        }
        return Map.of("code", 0);
    }
}

record Replenishment(Map<String, Object> article, Map<String, Object> policy) {
    int orderFor(Map<String, Object> stock) {
        int available = Math.max((int) stock.get("onHand") - (int) stock.get("reserved"), 0);
        int packSize = (int) article.get("packSize");
        if (policy.get("kind").equals("fixed")) {
            if (available >= (int) policy.get("minimumStock")) {
                return 0;
            }
            return ((int) policy.get("batch") + packSize - 1) / packSize * packSize;
        }
        int minimum = (int) policy.get("dailyDemand") * ((int) policy.get("leadDays") + (int) policy.get("safetyDays"));
        if (available >= minimum) {
            return 0;
        }
        int target = minimum + (int) policy.get("dailyDemand") * 7;
        int order = Math.max(target - available, 0);
        return (order + packSize - 1) / packSize * packSize;
    }
}
//---HARNESS---
class Harness {
    static void hshow(Map<String, Object> hx) {
        int hcode = (int) hx.get("code");
        String hdetail = hcode == 1 ? "" + hx.get("missing") : hcode == 2 ? (String) hx.get("reason") : "-";
        System.out.println(hcode + " " + StockStatus.isPickable(hx) + " " + hdetail);
    }
    static void hstock(Map<String, Object> hx) {
        System.out.println(hx.get("onHand") + " " + hx.get("reserved") + " " + Math.max((int) hx.get("onHand") - (int) hx.get("reserved"), 0));
    }
    public static void main(String[] args) {
        Map<String, Object> hbox = Map.of("sku", "AMB-1", "packSize", 12, "handling", Map.of("kind", "ambient"));
        Map<String, Object> hcold = Map.of("sku", "CLD-2", "packSize", 6, "handling", Map.of("kind", "chilled", "coldZoneSeconds", 30));
        Map<String, Object> hacid = Map.of("sku", "HAZ-3", "packSize", 4, "handling", Map.of("kind", "hazardous", "piecesPerTrip", 10));
        Map<String, Object> hfix = Map.of("kind", "fixed", "minimumStock", 50, "batch", 30), hdem = Map.of("kind", "demand", "dailyDemand", 8, "leadDays", 3, "safetyDays", 2);
        Map<String, Object> hs1 = Map.of("onHand", 100, "reserved", 20), hs2 = Map.of("onHand", 45, "reserved", 20), hs3 = Map.of("onHand", 10, "reserved", 15);
        Map<String, Object> hok = Map.of("code", 0), hlow = Map.of("code", 1, "missing", 1), hold = Map.of("code", 2, "reason", "OLD");
        System.out.println(Picking.pickSeconds(hbox, 30));
        System.out.println(Picking.pickSeconds(hcold, 31));
        System.out.println(Picking.pickSeconds(hacid, 25));
        System.out.println(Picking.totalSeconds(List.of(Map.of("article", hbox, "wanted", 30), Map.of("article", hcold, "wanted", 31), Map.of("article", hacid, "wanted", 25))));
        hstock(Stock.change(hs1, 30, false, false));
        hstock(Stock.change(hs1, 10, false, true));
        hstock(Stock.change(hs2, 40, false, true));
        hstock(Stock.change(hs3, 60, true, false));
        hshow(StockCheck.assess(hok, hs1, hfix, null, false, false));
        hshow(StockCheck.assess(hok, hs2, hfix, null, false, false));
        hshow(StockCheck.assess(hlow, hs1, hdem, null, false, false));
        hshow(StockCheck.assess(hlow, hs3, hdem, null, false, false));
        hshow(StockCheck.assess(hold, hs1, hfix, null, false, false));
        hshow(StockCheck.assess(hok, null, null, "DMG", true, false));
        hshow(StockCheck.assess(hold, null, null, "DMG", true, false));
        hshow(StockCheck.assess(hold, hs2, hfix, null, false, true));
        System.out.println(Picking.pickable(hok, hs1, hbox, 30));
        System.out.println(Picking.pickable(hok, hs2, hbox, 30));
        System.out.println(Picking.pickable(hlow, hs2, hbox, 30));
        System.out.println(Picking.pickable(hlow, hs2, hcold, 5));
        System.out.println(Picking.pickable(hold, hs1, hbox, 30));
        System.out.println(new Replenishment(hbox, hfix).orderFor(hs1));
        System.out.println(new Replenishment(hbox, hfix).orderFor(hs2));
        System.out.println(new Replenishment(hcold, hdem).orderFor(hs1));
        System.out.println(new Replenishment(hcold, hdem).orderFor(hs2));
        System.out.println(new Replenishment(hacid, hdem).orderFor(hs3));
    }
}
