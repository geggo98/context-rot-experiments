import java.util.List;

/**
 * A quantity of an article counted in single pieces.
 * Subtraction never goes below zero, so a quantity can never become negative.
 */
record Units(int pieces) {
    Units plus(Units other) { return new Units(pieces + other.pieces); }
    Units less(Units other) { return new Units(Math.max(pieces - other.pieces, 0)); }
    Units atMost(Units limit) { return pieces > limit.pieces ? limit : this; }
    // Rounds down to complete packs; leftover loose pieces are dropped.
    Units wholePacks(int packSize) { return new Units(pieces / packSize * packSize); }
    // Rounds up to complete packs, because orders and trips work in full packs.
    Units roundedToPacks(int packSize) { return new Units((pieces + packSize - 1) / packSize * packSize); }
    boolean covers(Units other) { return pieces >= other.pieces; }
}

/**
 * Stock of one article: pieces physically on hand and pieces already promised to orders.
 * Only the unreserved remainder is available for new demand.
 */
record Stock(Units onHand, Units reserved) {
    Units available() { return onHand.less(reserved); }
    Stock reserving(Units units) { return new Stock(onHand, reserved.plus(units)); }
    // Shipping fulfils a reservation: the goods leave the shelf and the promise is released.
    Stock shipping(Units units) { return new Stock(onHand.less(units), reserved.less(units)); }
    Stock receiving(Units units) { return new Stock(onHand.plus(units), reserved); }
}

/** Status of an article's stock; quarantined goods (for example damaged) must not be picked. */
sealed interface StockStatus permits Sufficient, Low, Quarantined {
    default boolean isPickable() { return !(this instanceof Quarantined); }
}
record Sufficient() implements StockStatus {}
// Available stock is below the reorder minimum by the given number of pieces.
record Low(Units missing) implements StockStatus {}
record Quarantined(String reason) implements StockStatus {}

/** How an article must be handled; adds extra time in seconds to its base pick time. */
sealed interface Handling permits Ambient, Chilled, Hazardous {
    int adjusted(int baseSeconds, Units picked);
}
record Ambient() implements Handling {
    public int adjusted(int baseSeconds, Units picked) { return baseSeconds; }
}
// Cold goods take a quarter longer to pick, plus a fixed time for entering the cold zone.
record Chilled(int coldZoneSeconds) implements Handling {
    static final int SLOWDOWN_DIVISOR = 4;
    public int adjusted(int baseSeconds, Units picked) { return baseSeconds + baseSeconds / SLOWDOWN_DIVISOR + coldZoneSeconds; }
}
// Hazardous goods may only be carried in limited amounts, so each started trip adds 45 seconds.
record Hazardous(int piecesPerTrip) implements Handling {
    static final int SECONDS_PER_TRIP = 45;
    public int adjusted(int baseSeconds, Units picked) {
        int trips = picked.roundedToPacks(piecesPerTrip).pieces() / piecesPerTrip;
        return baseSeconds + trips * SECONDS_PER_TRIP;
    }
}

/**
 * A stocked article, identified by its SKU and sold in packs of {@code packSize} pieces.
 * A full pack takes a fixed time to pick, loose pieces take a time per piece.
 */
record Article(String sku, int packSize, Handling handling) {
    static final int SECONDS_PER_PACK = 20;
    static final int SECONDS_PER_LOOSE_PIECE = 6;
    // Pick time in seconds: full packs plus loose remainder, then adjusted for handling.
    int pickSeconds(Units picked) {
        int packs = picked.pieces() / packSize;
        int loose = picked.pieces() % packSize;
        return handling.adjusted(packs * SECONDS_PER_PACK + loose * SECONDS_PER_LOOSE_PIECE, picked);
    }
}

/** Decides when stock is too low and how many pieces to reorder, always in whole packs. */
sealed interface ReorderPolicy permits FixedMinimum, DemandCover {
    Units minimumStock();
    Units suggested(Units available, int packSize);
}
// Reorders a fixed batch as soon as available stock falls below a fixed minimum.
record FixedMinimum(Units minimumStock, Units batch) implements ReorderPolicy {
    public Units suggested(Units available, int packSize) {
        return available.covers(minimumStock) ? new Units(0) : batch.roundedToPacks(packSize);
    }
}
/**
 * Keeps enough stock to cover daily demand during the supplier lead time plus safety days.
 * When below that minimum, it orders up to the minimum plus one week of demand,
 * so the article does not need to be reordered again before the next weekly review.
 */
record DemandCover(int dailyDemand, int leadDays, int safetyDays) implements ReorderPolicy {
    static final int REVIEW_DAYS = 7;
    public Units minimumStock() { return new Units(dailyDemand * (leadDays + safetyDays)); }
    public Units suggested(Units available, int packSize) {
        if (available.covers(minimumStock())) { return new Units(0); }
        Units target = minimumStock().plus(new Units(dailyDemand * REVIEW_DAYS));
        return target.less(available).roundedToPacks(packSize);
    }
}

// Reorder suggestions are based on available stock, so reserved pieces count as already gone.
record Replenishment(Article article, ReorderPolicy policy) {
    Units orderFor(Stock stock) { return policy.suggested(stock.available(), article.packSize()); }
}

/** Status transitions for an article's stock. */
final class StockCheck {
    // Quarantine is sticky: a stock check never lifts it, only an explicit release does.
    static StockStatus assessed(StockStatus status, Stock stock, ReorderPolicy policy) {
        if (status instanceof Quarantined) { return status; }
        Units missing = policy.minimumStock().less(stock.available());
        return missing.pieces() > 0 ? new Low(missing) : new Sufficient();
    }
    // Blocking already quarantined stock keeps the original reason.
    static StockStatus blocked(StockStatus status, String reason) { return status instanceof Quarantined ? status : new Quarantined(reason); }
    static StockStatus released(Stock stock, ReorderPolicy policy) { return assessed(new Sufficient(), stock, policy); }
}

record PickLine(Article article, Units wanted) {}

/** Rules for how much may be picked and how long picking takes. */
final class Picking {
    /**
     * Never picks more than is available. When stock is low, only whole packs are picked,
     * so no packs are opened for loose pieces; quarantined stock yields nothing.
     */
    static Units pickable(StockStatus status, Stock stock, Article article, Units wanted) {
        Units capped = wanted.atMost(stock.available());
        return switch (status) {
            case Sufficient sufficient -> capped;
            case Low low -> capped.wholePacks(article.packSize());
            case Quarantined quarantined -> new Units(0);
        };
    }
    // Total pick time in seconds for the requested (not the capped) quantities.
    static int totalSeconds(List<PickLine> lines) {
        return lines.stream().map(line -> line.article().pickSeconds(line.wanted())).reduce(0, Integer::sum);
    }
}
