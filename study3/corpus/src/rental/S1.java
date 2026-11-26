import java.util.List;
import java.util.Map;

// stage: 0 reserved, 1 onRoad, 2 returned, 3 cancelled
final class Price {
    static final int WHOLE_PERCENT = 100;
    static int plus(int cents, int addend) { return cents + addend; }
    static int times(int cents, int multiple) { return cents * multiple; }
    static int share(int cents, int percent) { return cents * percent / WHOLE_PERCENT; }
    static int atMost(int cents, int cap) { return cents < cap ? cents : cap; }
}

final class Period {
    static final int DAYS_PER_WEEK = 7;
    static int days(Map<String, Object> period) { return Math.max((int) period.get("dropoffDay") - (int) period.get("pickupDay"), 1); }
    static int weeks(Map<String, Object> period) { return days(period) / DAYS_PER_WEEK; }
    static int oddDays(Map<String, Object> period) { return days(period) % DAYS_PER_WEEK; }
}

final class Mileage {
    static int driven(Map<String, Object> mileage) { return (int) mileage.get("kmIn") - (int) mileage.get("kmOut"); }
    static int over(Map<String, Object> mileage, int allowance) { return Math.max(driven(mileage) - allowance, 0); }
}

final class RentalState {
    static boolean isOpen(Map<String, Object> state) { return (int) state.get("stage") <= 1; }
}

final class Vehicle {
    static int dailyRate(Map<String, Object> vehicle) {
        return switch ((String) vehicle.get("category")) {
            case "van" -> Van.dailyRate(vehicle);
            case "electric" -> Electric.dailyRate(vehicle);
            default -> Compact.dailyRate();
        };
    }
    static int kmCharge(Map<String, Object> vehicle, Map<String, Object> mileage, Map<String, Object> period) {
        return switch ((String) vehicle.get("category")) {
            case "van" -> Van.kmCharge(mileage, period);
            case "electric" -> Electric.kmCharge();
            default -> Compact.kmCharge(mileage, period);
        };
    }
}
final class Compact {
    static final int BASE_CENTS = 3900, FREE_KM_PER_DAY = 150, CENTS_PER_EXTRA_KM = 25;
    static int dailyRate() { return BASE_CENTS; }
    static int kmCharge(Map<String, Object> mileage, Map<String, Object> period) { return Price.times(CENTS_PER_EXTRA_KM, Mileage.over(mileage, FREE_KM_PER_DAY * Period.days(period))); }
}
final class Van {
    static final int BASE_CENTS = 6900, PAYLOAD_STEP_KG = 500, CENTS_PER_STEP = 1000, FREE_KM_PER_DAY = 100, CENTS_PER_EXTRA_KM = 40;
    static int startedSteps(Map<String, Object> vehicle) { return ((int) vehicle.get("payloadKg") + PAYLOAD_STEP_KG - 1) / PAYLOAD_STEP_KG; }
    static int dailyRate(Map<String, Object> vehicle) { return Price.plus(BASE_CENTS, Price.times(CENTS_PER_STEP, startedSteps(vehicle))); }
    static int kmCharge(Map<String, Object> mileage, Map<String, Object> period) { return Price.times(CENTS_PER_EXTRA_KM, Mileage.over(mileage, FREE_KM_PER_DAY * Period.days(period))); }
}
final class Electric {
    static final int BASE_CENTS = 5000, RATE_PER_KWH = 20;
    static int dailyRate(Map<String, Object> vehicle) { return BASE_CENTS + (int) vehicle.get("batteryKwh") * RATE_PER_KWH; }
    static int kmCharge() { return 0; }
}

final class Coverage {
    static int premium(Map<String, Object> coverage, Map<String, Object> period) {
        return switch ((String) coverage.get("category")) {
            case "partial" -> PartialCover.premium(period);
            case "full" -> FullCover.premium(period);
            default -> LiabilityOnly.premium();
        };
    }
    static int ownShare(Map<String, Object> coverage, int damage) {
        return switch ((String) coverage.get("category")) {
            case "partial" -> PartialCover.ownShare(coverage, damage);
            case "full" -> FullCover.ownShare();
            default -> LiabilityOnly.ownShare(damage);
        };
    }
}
final class LiabilityOnly {
    static int premium() { return 0; }
    static int ownShare(int damage) { return damage; }
}
final class PartialCover {
    static final int CENTS_PER_DAY = 900;
    static int premium(Map<String, Object> period) { return Price.times(CENTS_PER_DAY, Period.days(period)); }
    static int ownShare(Map<String, Object> coverage, int damage) { return Price.atMost(damage, (int) coverage.get("deductible")); }
}
final class FullCover {
    static final int CENTS_PER_DAY = 1800, MAX_BILLED_DAYS = 14;
    static int premium(Map<String, Object> period) { return Price.times(CENTS_PER_DAY, Math.min(Period.days(period), MAX_BILLED_DAYS)); }
    static int ownShare() { return 0; }
}

final class Driver {
    static final int YOUNG_BELOW = 25, YOUNG_CENTS_PER_DAY = 1200;
    static int surcharge(Map<String, Object> driver, Map<String, Object> period) { return (int) driver.get("age") < YOUNG_BELOW ? Price.times(YOUNG_CENTS_PER_DAY, Period.days(period)) : 0; }
}

record Invoicer(int seasonPercent) {
    static final int PAID_DAYS_PER_WEEK = 5;
    int rent(Map<String, Object> vehicle, Map<String, Object> period) {
        int rate = Vehicle.dailyRate(vehicle);
        return Price.share(Price.plus(Price.times(rate, Period.weeks(period) * PAID_DAYS_PER_WEEK), Price.times(rate, Period.oddDays(period))), seasonPercent);
    }
    int total(Map<String, Object> agreement) {
        Map<String, Object> vehicle = (Map<String, Object>) agreement.get("vehicle");
        Map<String, Object> period = (Map<String, Object>) agreement.get("period");
        return Price.plus(Price.plus(rent(vehicle, period), Vehicle.kmCharge(vehicle, (Map<String, Object>) agreement.get("mileage"), period)), Coverage.premium((Map<String, Object>) agreement.get("coverage"), period));
    }
    int totalWithDriver(Map<String, Object> agreement, Map<String, Object> driver) { return Price.plus(total(agreement), Driver.surcharge(driver, (Map<String, Object>) agreement.get("period"))); }
    int afterDamage(Map<String, Object> agreement, int damage) { return Price.plus(total(agreement), Coverage.ownShare((Map<String, Object>) agreement.get("coverage"), damage)); }
    int monthRevenue(List<Map<String, Object>> agreements) { return agreements.stream().map(this::total).reduce(0, Price::plus); }
}

final class RentalDesk {
    static Map<String, Object> handOver(Map<String, Object> state, String customer, int today, int kmNow) {
        return switch ((int) state.get("stage")) {
            case 0 -> today > (int) state.get("validUntil") ? Map.of("stage", 3, "cancelledOn", today)
                : state.get("customer").equals(customer) ? Map.of("stage", 1, "customer", customer, "pickedUpOn", today, "kmAtPickup", kmNow) : state;
            default -> state;
        };
    }
    static Map<String, Object> takeBack(Map<String, Object> state, int today, int kmNow) {
        return (int) state.get("stage") == 1 ? Map.of("stage", 2, "period", Map.of("pickupDay", state.get("pickedUpOn"), "dropoffDay", today), "mileage", Map.of("kmOut", state.get("kmAtPickup"), "kmIn", kmNow)) : state;
    }
    static Map<String, Object> cancel(Map<String, Object> state, int today) { return (int) state.get("stage") == 0 ? Map.of("stage", 3, "cancelledOn", today) : state; }
}
//---HARNESS---
class Harness {
    static void hshow(Map<String, Object> hx) { System.out.println(hx.get("stage") + " " + RentalState.isOpen(hx)); }
    static Map<String, Object> hdeal(Map<String, Object> hv, Map<String, Object> hc, Map<String, Object> hp, Map<String, Object> hm) { return Map.of("vehicle", hv, "coverage", hc, "period", hp, "mileage", hm); }
    public static void main(String[] args) {
        Invoicer hlow = new Invoicer(80), hpeak = new Invoicer(120);
        Map<String, Object> hsmall = Map.of("category", "compact"), hbig = Map.of("category", "van", "payloadKg", 1200), hev = Map.of("category", "electric", "batteryKwh", 64);
        Map<String, Object> hbare = Map.of("category", "liability"), hpart = Map.of("category", "partial", "deductible", 50000), hfull = Map.of("category", "full");
        Map<String, Object> hshort = Map.of("pickupDay", 10, "dropoffDay", 12), hsame = Map.of("pickupDay", 5, "dropoffDay", 5), hlong = Map.of("pickupDay", 0, "dropoffDay", 23);
        Map<String, Object> hnear = Map.of("kmOut", 1000, "kmIn", 1200), hfar = Map.of("kmOut", 2000, "kmIn", 8000);
        Map<String, Object> hyoung = Map.of("licence", "L1", "age", 22), hadult = Map.of("licence", "L2", "age", 40);
        Map<String, Object> ha1 = hdeal(hsmall, hbare, hshort, hnear), ha2 = hdeal(hbig, hpart, hlong, hfar), ha3 = hdeal(hev, hfull, hlong, hfar);
        Map<String, Object> ha4 = hdeal(hbig, hfull, hsame, hnear), ha5 = hdeal(hsmall, hpart, hsame, hfar);
        System.out.println(hlow.total(ha1));
        System.out.println(hlow.total(ha2));
        System.out.println(hlow.total(ha3));
        System.out.println(hpeak.total(ha4));
        System.out.println(hpeak.total(ha5));
        System.out.println(hpeak.totalWithDriver(ha1, hyoung));
        System.out.println(hlow.totalWithDriver(ha2, hadult));
        System.out.println(hlow.afterDamage(ha1, 30000));
        System.out.println(hlow.afterDamage(ha2, 30000));
        System.out.println(hpeak.afterDamage(ha5, 80000));
        System.out.println(hpeak.afterDamage(ha3, 80000));
        List<Map<String, Object>> hall = List.of(ha1, ha2, ha3, ha4, ha5);
        System.out.println(hlow.monthRevenue(hall));
        System.out.println(hpeak.monthRevenue(hall));
        Map<String, Object> hres = Map.of("stage", 0, "customer", "Ann", "validUntil", 20), hroad = Map.of("stage", 1, "customer", "Ann", "pickedUpOn", 15, "kmAtPickup", 1000);
        hshow(RentalDesk.handOver(hres, "Ann", 15, 1000));
        hshow(RentalDesk.handOver(hres, "Ann", 21, 1000));
        hshow(RentalDesk.handOver(hres, "Bob", 15, 1000));
        hshow(RentalDesk.handOver(hroad, "Bob", 16, 1000));
        hshow(RentalDesk.takeBack(hroad, 18, 1400));
        hshow(RentalDesk.takeBack(hres, 18, 1400));
        hshow(RentalDesk.cancel(hres, 18));
        hshow(RentalDesk.cancel(hroad, 18));
        Map<String, Object> hback = RentalDesk.takeBack(hroad, 18, 1400);
        System.out.println(Period.days((Map<String, Object>) hback.get("period")));
        System.out.println(Mileage.driven((Map<String, Object>) hback.get("mileage")));
    }
}
