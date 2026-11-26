import java.util.List;
import java.util.Map;

// status code: 0 sufficient, 1 low, 2 quarantined
final class Units {
    static int plus(int pieces, int other) { return pieces + other; }
    static int less(int pieces, int other) { return Math.max(pieces - other, 0); }
    static int atMost(int pieces, int limit) { return pieces > limit ? limit : pieces; }
    static int wholePacks(int pieces, int packSize) { return pieces / packSize * packSize; }
    static int roundedToPacks(int pieces, int packSize) { return (pieces + packSize - 1) / packSize * packSize; }
    static boolean covers(int pieces, int other) { return pieces >= other; }
}

final class Stock {
    static int available(Map<String, Object> stock) { return Units.less((int) stock.get("onHand"), (int) stock.get("reserved")); }
    static Map<String, Object> reserving(Map<String, Object> stock, int units) {
        return Map.of("onHand", stock.get("onHand"), "reserved", Units.plus((int) stock.get("reserved"), units));
    }
    static Map<String, Object> shipping(Map<String, Object> stock, int units) {
        return Map.of("onHand", Units.less((int) stock.get("onHand"), units), "reserved", Units.less((int) stock.get("reserved"), units));
    }
    static Map<String, Object> receiving(Map<String, Object> stock, int units) {
        return Map.of("onHand", Units.plus((int) stock.get("onHand"), units), "reserved", stock.get("reserved"));
    }
}

final class StockStatus {
    static boolean isPickable(Map<String, Object> status) { return (int) status.get("code") != 2; }
}

final class Handling {
    static final int SLOWDOWN_DIVISOR = 4;
    static final int SECONDS_PER_TRIP = 45;
    static int adjusted(Map<String, Object> handling, int baseSeconds, int picked) {
        return switch ((String) handling.get("kind")) {
            case "chilled" -> baseSeconds + baseSeconds / SLOWDOWN_DIVISOR + (int) handling.get("coldZoneSeconds");
            case "hazardous" -> {
                int piecesPerTrip = (int) handling.get("piecesPerTrip");
                int trips = Units.roundedToPacks(picked, piecesPerTrip) / piecesPerTrip;
                yield baseSeconds + trips * SECONDS_PER_TRIP;
            }
            default -> baseSeconds;
        };
    }
}

final class Article {
    static final int SECONDS_PER_PACK = 20;
    static final int SECONDS_PER_LOOSE_PIECE = 6;
    static int pickSeconds(Map<String, Object> article, int picked) {
        int packs = picked / (int) article.get("packSize");
        int loose = picked % (int) article.get("packSize");
        return Handling.adjusted((Map<String, Object>) article.get("handling"), packs * SECONDS_PER_PACK + loose * SECONDS_PER_LOOSE_PIECE, picked);
    }
}

final class ReorderPolicy {
    static int minimumStock(Map<String, Object> policy) {
        return policy.get("kind").equals("fixed") ? (int) policy.get("minimumStock") : DemandCover.minimumStock(policy);
    }
    static int suggested(Map<String, Object> policy, int available, int packSize) {
        return policy.get("kind").equals("fixed") ? FixedMinimum.suggested(policy, available, packSize) : DemandCover.suggested(policy, available, packSize);
    }
}
final class FixedMinimum {
    static int suggested(Map<String, Object> policy, int available, int packSize) {
        return Units.covers(available, (int) policy.get("minimumStock")) ? 0 : Units.roundedToPacks((int) policy.get("batch"), packSize);
    }
}
final class DemandCover {
    static final int REVIEW_DAYS = 7;
    static int minimumStock(Map<String, Object> policy) {
        return (int) policy.get("dailyDemand") * ((int) policy.get("leadDays") + (int) policy.get("safetyDays"));
    }
    static int suggested(Map<String, Object> policy, int available, int packSize) {
        if (Units.covers(available, minimumStock(policy))) { return 0; }
        int target = Units.plus(minimumStock(policy), (int) policy.get("dailyDemand") * REVIEW_DAYS);
        return Units.roundedToPacks(Units.less(target, available), packSize);
    }
}

record Replenishment(Map<String, Object> article, Map<String, Object> policy) {
    int orderFor(Map<String, Object> stock) { return ReorderPolicy.suggested(policy, Stock.available(stock), (int) article.get("packSize")); }
}

final class StockCheck {
    static Map<String, Object> assessed(Map<String, Object> status, Map<String, Object> stock, Map<String, Object> policy) {
        if ((int) status.get("code") == 2) { return status; }
        int missing = Units.less(ReorderPolicy.minimumStock(policy), Stock.available(stock));
        return missing > 0 ? Map.of("code", 1, "missing", missing) : Map.of("code", 0);
    }
    static Map<String, Object> blocked(Map<String, Object> status, String reason) { return (int) status.get("code") == 2 ? status : Map.of("code", 2, "reason", reason); }
    static Map<String, Object> released(Map<String, Object> stock, Map<String, Object> policy) { return assessed(Map.of("code", 0), stock, policy); }
}

final class Picking {
    static int pickable(Map<String, Object> status, Map<String, Object> stock, Map<String, Object> article, int wanted) {
        int capped = Units.atMost(wanted, Stock.available(stock));
        return switch ((int) status.get("code")) {
            case 0 -> capped;
            case 1 -> Units.wholePacks(capped, (int) article.get("packSize"));
            default -> 0;
        };
    }
    static int totalSeconds(List<Map<String, Object>> lines) {
        return lines.stream().map(line -> Article.pickSeconds((Map<String, Object>) line.get("article"), (int) line.get("wanted"))).reduce(0, Integer::sum);
    }
}
//---HARNESS---
class Harness {
    static void hshow(Map<String, Object> hx) {
        int hcode = (int) hx.get("code");
        String hdetail = hcode == 1 ? "" + hx.get("missing") : hcode == 2 ? (String) hx.get("reason") : "-";
        System.out.println(hcode + " " + StockStatus.isPickable(hx) + " " + hdetail);
    }
    static void hstock(Map<String, Object> hx) { System.out.println(hx.get("onHand") + " " + hx.get("reserved") + " " + Stock.available(hx)); }
    public static void main(String[] args) {
        Map<String, Object> hbox = Map.of("sku", "AMB-1", "packSize", 12, "handling", Map.of("kind", "ambient"));
        Map<String, Object> hcold = Map.of("sku", "CLD-2", "packSize", 6, "handling", Map.of("kind", "chilled", "coldZoneSeconds", 30));
        Map<String, Object> hacid = Map.of("sku", "HAZ-3", "packSize", 4, "handling", Map.of("kind", "hazardous", "piecesPerTrip", 10));
        Map<String, Object> hfix = Map.of("kind", "fixed", "minimumStock", 50, "batch", 30), hdem = Map.of("kind", "demand", "dailyDemand", 8, "leadDays", 3, "safetyDays", 2);
        Map<String, Object> hs1 = Map.of("onHand", 100, "reserved", 20), hs2 = Map.of("onHand", 45, "reserved", 20), hs3 = Map.of("onHand", 10, "reserved", 15);
        Map<String, Object> hok = Map.of("code", 0), hlow = Map.of("code", 1, "missing", 1), hold = Map.of("code", 2, "reason", "OLD");
        System.out.println(Article.pickSeconds(hbox, 30));
        System.out.println(Article.pickSeconds(hcold, 31));
        System.out.println(Article.pickSeconds(hacid, 25));
        System.out.println(Picking.totalSeconds(List.of(Map.of("article", hbox, "wanted", 30), Map.of("article", hcold, "wanted", 31), Map.of("article", hacid, "wanted", 25))));
        hstock(Stock.reserving(hs1, 30));
        hstock(Stock.shipping(hs1, 10));
        hstock(Stock.shipping(hs2, 40));
        hstock(Stock.receiving(hs3, 60));
        hshow(StockCheck.assessed(hok, hs1, hfix));
        hshow(StockCheck.assessed(hok, hs2, hfix));
        hshow(StockCheck.assessed(hlow, hs1, hdem));
        hshow(StockCheck.assessed(hlow, hs3, hdem));
        hshow(StockCheck.assessed(hold, hs1, hfix));
        hshow(StockCheck.blocked(hok, "DMG"));
        hshow(StockCheck.blocked(hold, "DMG"));
        hshow(StockCheck.released(hs2, hfix));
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
