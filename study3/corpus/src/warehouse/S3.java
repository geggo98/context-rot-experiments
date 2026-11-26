import java.util.HashMap;
import java.util.List;
import java.util.Map;

// status code: 0 sufficient, 1 low, 2 quarantined
final class Picking {
    static int total;
    static int lastSeconds;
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
        lastSeconds = seconds;
        return seconds;
    }
    static int totalSeconds(List<Map<String, Object>> lines) {
        total = 0;
        Thread background = new Thread(() -> {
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
                lastSeconds = seconds;
                total = total + seconds;
            }
        });
        background.start();
        try {
            background.join();
        } catch (InterruptedException interrupted) {
            throw new IllegalStateException(interrupted);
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
    static void change(Map<String, Object> stock, int units, boolean inbound, boolean shipping) {
        if (inbound) {
            stock.put("onHand", (int) stock.get("onHand") + units);
        } else if (shipping) {
            stock.put("onHand", Math.max((int) stock.get("onHand") - units, 0));
            stock.put("reserved", Math.max((int) stock.get("reserved") - units, 0));
        } else {
            stock.put("reserved", (int) stock.get("reserved") + units);
        }
    }
}

final class StockStatus {
    static boolean isPickable(Map<String, Object> status) { return (int) status.get("code") != 2; }
}

final class StockCheck {
    static void assess(Map<String, Object> status, Map<String, Object> stock, Map<String, Object> policy, String reason, boolean block, boolean release) {
        if (block) {
            if ((int) status.get("code") != 2) {
                status.put("code", 2);
                status.put("reason", reason);
            }
            return;
        }
        if (!release && (int) status.get("code") == 2) {
            return;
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
            status.put("code", 1);
            status.put("missing", missing);
        } else {
            status.put("code", 0);
        }
    }
}

final class Replenishment {
    static int lastOrder;
    Map<String, Object> article;
    Map<String, Object> policy;
    Replenishment(Map<String, Object> article, Map<String, Object> policy) {
        this.article = article;
        this.policy = policy;
    }
    int orderFor(Map<String, Object> stock) {
        int available = Math.max((int) stock.get("onHand") - (int) stock.get("reserved"), 0);
        int packSize = (int) article.get("packSize");
        if (policy.get("kind").equals("fixed")) {
            if (available >= (int) policy.get("minimumStock")) {
                lastOrder = 0;
                return lastOrder;
            }
            lastOrder = ((int) policy.get("batch") + packSize - 1) / packSize * packSize;
            return lastOrder;
        }
        int minimum = (int) policy.get("dailyDemand") * ((int) policy.get("leadDays") + (int) policy.get("safetyDays"));
        if (available >= minimum) {
            lastOrder = 0;
            return lastOrder;
        }
        int target = minimum + (int) policy.get("dailyDemand") * 7;
        int order = Math.max(target - available, 0);
        lastOrder = (order + packSize - 1) / packSize * packSize;
        return lastOrder;
    }
}
//---HARNESS---
class Harness {
    static void hshow(Map<String, Object> hx) {
        int hcode = (int) hx.get("code");
        String hdetail = hcode == 1 ? "" + hx.get("missing") : hcode == 2 ? (String) hx.get("reason") : "-";
        System.out.println(hcode + " " + StockStatus.isPickable(hx) + " " + hdetail);
    }
    static void hchange(Map<String, Object> hinit, int hn, boolean hin, boolean hout) {
        Map<String, Object> hx = new HashMap<>(hinit);
        Stock.change(hx, hn, hin, hout);
        System.out.println(hx.get("onHand") + " " + hx.get("reserved") + " " + Math.max((int) hx.get("onHand") - (int) hx.get("reserved"), 0));
    }
    static void hassess(Map<String, Object> hinit, Map<String, Object> hst, Map<String, Object> hpol, String hwhy, boolean hb, boolean hr) {
        Map<String, Object> hx = new HashMap<>(hinit);
        StockCheck.assess(hx, hst, hpol, hwhy, hb, hr);
        hshow(hx);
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
        hchange(hs1, 30, false, false);
        hchange(hs1, 10, false, true);
        hchange(hs2, 40, false, true);
        hchange(hs3, 60, true, false);
        hassess(hok, hs1, hfix, null, false, false);
        hassess(hok, hs2, hfix, null, false, false);
        hassess(hlow, hs1, hdem, null, false, false);
        hassess(hlow, hs3, hdem, null, false, false);
        hassess(hold, hs1, hfix, null, false, false);
        hassess(hok, null, null, "DMG", true, false);
        hassess(hold, null, null, "DMG", true, false);
        hassess(hold, hs2, hfix, null, false, true);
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
