import java.util.List;

record Units(int pieces) {
    Units plus(Units other) { return new Units(pieces + other.pieces); }
    Units less(Units other) { return new Units(Math.max(pieces - other.pieces, 0)); }
    Units atMost(Units limit) { return pieces > limit.pieces ? limit : this; }
    Units wholePacks(int packSize) { return new Units(pieces / packSize * packSize); }
    Units roundedToPacks(int packSize) { return new Units((pieces + packSize - 1) / packSize * packSize); }
    boolean covers(Units other) { return pieces >= other.pieces; }
}

record Stock(Units onHand, Units reserved) {
    Units available() { return onHand.less(reserved); }
    Stock reserving(Units units) { return new Stock(onHand, reserved.plus(units)); }
    Stock shipping(Units units) { return new Stock(onHand.less(units), reserved.less(units)); }
    Stock receiving(Units units) { return new Stock(onHand.plus(units), reserved); }
}

sealed interface StockStatus permits Sufficient, Low, Quarantined {
    default boolean isPickable() { return !(this instanceof Quarantined); }
}
record Sufficient() implements StockStatus {}
record Low(Units missing) implements StockStatus {}
record Quarantined(String reason) implements StockStatus {}

sealed interface Handling permits Ambient, Chilled, Hazardous {
    int adjusted(int baseSeconds, Units picked);
}
record Ambient() implements Handling {
    public int adjusted(int baseSeconds, Units picked) { return baseSeconds; }
}
record Chilled(int coldZoneSeconds) implements Handling {
    static final int SLOWDOWN_DIVISOR = 4;
    public int adjusted(int baseSeconds, Units picked) { return baseSeconds + baseSeconds / SLOWDOWN_DIVISOR + coldZoneSeconds; }
}
record Hazardous(int piecesPerTrip) implements Handling {
    static final int SECONDS_PER_TRIP = 45;
    public int adjusted(int baseSeconds, Units picked) {
        int trips = picked.roundedToPacks(piecesPerTrip).pieces() / piecesPerTrip;
        return baseSeconds + trips * SECONDS_PER_TRIP;
    }
}

record Article(String sku, int packSize, Handling handling) {
    static final int SECONDS_PER_PACK = 20;
    static final int SECONDS_PER_LOOSE_PIECE = 6;
    int pickSeconds(Units picked) {
        int packs = picked.pieces() / packSize;
        int loose = picked.pieces() % packSize;
        return handling.adjusted(packs * SECONDS_PER_PACK + loose * SECONDS_PER_LOOSE_PIECE, picked);
    }
}

sealed interface ReorderPolicy permits FixedMinimum, DemandCover {
    Units minimumStock();
    Units suggested(Units available, int packSize);
}
record FixedMinimum(Units minimumStock, Units batch) implements ReorderPolicy {
    public Units suggested(Units available, int packSize) {
        return available.covers(minimumStock) ? new Units(0) : batch.roundedToPacks(packSize);
    }
}
record DemandCover(int dailyDemand, int leadDays, int safetyDays) implements ReorderPolicy {
    static final int REVIEW_DAYS = 7;
    public Units minimumStock() { return new Units(dailyDemand * (leadDays + safetyDays)); }
    public Units suggested(Units available, int packSize) {
        if (available.covers(minimumStock())) { return new Units(0); }
        Units target = minimumStock().plus(new Units(dailyDemand * REVIEW_DAYS));
        return target.less(available).roundedToPacks(packSize);
    }
}

record Replenishment(Article article, ReorderPolicy policy) {
    Units orderFor(Stock stock) { return policy.suggested(stock.available(), article.packSize()); }
}

final class StockCheck {
    static StockStatus assessed(StockStatus status, Stock stock, ReorderPolicy policy) {
        if (status instanceof Quarantined) { return status; }
        Units missing = policy.minimumStock().less(stock.available());
        return missing.pieces() > 0 ? new Low(missing) : new Sufficient();
    }
    static StockStatus blocked(StockStatus status, String reason) { return status instanceof Quarantined ? status : new Quarantined(reason); }
    static StockStatus released(Stock stock, ReorderPolicy policy) { return assessed(new Sufficient(), stock, policy); }
}

record PickLine(Article article, Units wanted) {}

final class Picking {
    static Units pickable(StockStatus status, Stock stock, Article article, Units wanted) {
        Units capped = wanted.atMost(stock.available());
        return switch (status) {
            case Sufficient sufficient -> capped;
            case Low low -> capped.wholePacks(article.packSize());
            case Quarantined quarantined -> new Units(0);
        };
    }
    static int totalSeconds(List<PickLine> lines) {
        return lines.stream().map(line -> line.article().pickSeconds(line.wanted())).reduce(0, Integer::sum);
    }
}
//---HARNESS---
class Harness {
    static void hshow(StockStatus hx) {
        String hdetail = switch (hx) {
            case Low hl -> "" + hl.missing().pieces();
            case Quarantined hq -> hq.reason();
            case Sufficient hf -> "-";
        };
        int hcode = hx instanceof Sufficient ? 0 : hx instanceof Low ? 1 : 2;
        System.out.println(hcode + " " + hx.isPickable() + " " + hdetail);
    }
    static void hstock(Stock hx) { System.out.println(hx.onHand().pieces() + " " + hx.reserved().pieces() + " " + hx.available().pieces()); }
    static Units hu(int hn) { return new Units(hn); }
    public static void main(String[] args) {
        Article hbox = new Article("AMB-1", 12, new Ambient());
        Article hcold = new Article("CLD-2", 6, new Chilled(30));
        Article hacid = new Article("HAZ-3", 4, new Hazardous(10));
        ReorderPolicy hfix = new FixedMinimum(hu(50), hu(30)), hdem = new DemandCover(8, 3, 2);
        Stock hs1 = new Stock(hu(100), hu(20)), hs2 = new Stock(hu(45), hu(20)), hs3 = new Stock(hu(10), hu(15));
        System.out.println(hbox.pickSeconds(hu(30)));
        System.out.println(hcold.pickSeconds(hu(31)));
        System.out.println(hacid.pickSeconds(hu(25)));
        System.out.println(Picking.totalSeconds(List.of(new PickLine(hbox, hu(30)), new PickLine(hcold, hu(31)), new PickLine(hacid, hu(25)))));
        hstock(hs1.reserving(hu(30)));
        hstock(hs1.shipping(hu(10)));
        hstock(hs2.shipping(hu(40)));
        hstock(hs3.receiving(hu(60)));
        hshow(StockCheck.assessed(new Sufficient(), hs1, hfix));
        hshow(StockCheck.assessed(new Sufficient(), hs2, hfix));
        hshow(StockCheck.assessed(new Low(hu(1)), hs1, hdem));
        hshow(StockCheck.assessed(new Low(hu(1)), hs3, hdem));
        hshow(StockCheck.assessed(new Quarantined("OLD"), hs1, hfix));
        hshow(StockCheck.blocked(new Sufficient(), "DMG"));
        hshow(StockCheck.blocked(new Quarantined("OLD"), "DMG"));
        hshow(StockCheck.released(hs2, hfix));
        System.out.println(Picking.pickable(new Sufficient(), hs1, hbox, hu(30)).pieces());
        System.out.println(Picking.pickable(new Sufficient(), hs2, hbox, hu(30)).pieces());
        System.out.println(Picking.pickable(new Low(hu(1)), hs2, hbox, hu(30)).pieces());
        System.out.println(Picking.pickable(new Low(hu(1)), hs2, hcold, hu(5)).pieces());
        System.out.println(Picking.pickable(new Quarantined("OLD"), hs1, hbox, hu(30)).pieces());
        System.out.println(new Replenishment(hbox, hfix).orderFor(hs1).pieces());
        System.out.println(new Replenishment(hbox, hfix).orderFor(hs2).pieces());
        System.out.println(new Replenishment(hcold, hdem).orderFor(hs1).pieces());
        System.out.println(new Replenishment(hcold, hdem).orderFor(hs2).pieces());
        System.out.println(new Replenishment(hacid, hdem).orderFor(hs3).pieces());
    }
}
