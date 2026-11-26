import java.util.HashMap;
import java.util.List;
import java.util.Map;

// stage: 0 reserved, 1 onRoad, 2 returned, 3 cancelled
final class RentalFactory {
    static final RentalFactory shared = new RentalFactory();
    static Map<String, Object> records = new HashMap<>();
    static StringBuilder display = new StringBuilder();
    Invoicer invoicer;
    Invoicer newInvoicer() {
        if (invoicer == null) {
            invoicer = new Invoicer();
        }
        invoicer.seasonPercent = (int) records.get("seasonPercent");
        return invoicer;
    }
}

final class Invoicer {
    static int revenue;
    static int lastDue;
    int seasonPercent;
    int total(Map<String, Object> agreement, Map<String, Object> driver, boolean hasDriver, int damage, boolean isDamaged) {
        Map<String, Object> vehicle = (Map<String, Object>) agreement.get("vehicle");
        Map<String, Object> coverage = (Map<String, Object>) agreement.get("coverage");
        Map<String, Object> period = (Map<String, Object>) agreement.get("period");
        Map<String, Object> mileage = (Map<String, Object>) agreement.get("mileage");
        int days = Math.max((int) period.get("dropoffDay") - (int) period.get("pickupDay"), 1);
        int driven = (int) mileage.get("kmIn") - (int) mileage.get("kmOut");
        int rate;
        int kmCharge;
        if (vehicle.get("category").equals("van")) {
            rate = 6900 + 1000 * (((int) vehicle.get("payloadKg") + 499) / 500);
            kmCharge = 40 * Math.max(driven - 100 * days, 0);
        } else if (vehicle.get("category").equals("electric")) {
            rate = 5000 + (int) vehicle.get("batteryKwh") * 20;
            kmCharge = 0;
        } else {
            rate = 3900;
            kmCharge = 25 * Math.max(driven - 150 * days, 0);
        }
        int rent = (rate * (days / 7 * 5) + rate * (days % 7)) * seasonPercent / 100;
        int premium = 0;
        if (coverage.get("category").equals("partial")) {
            premium = 900 * days;
        } else if (coverage.get("category").equals("full")) {
            premium = 1800 * Math.min(days, 14);
        }
        int due = rent + kmCharge + premium;
        if (hasDriver && (int) driver.get("age") < 25) {
            due = due + 1200 * days;
        }
        if (isDamaged) {
            int ownShare = damage;
            if (coverage.get("category").equals("partial")) {
                if (damage > (int) coverage.get("deductible")) {
                    ownShare = (int) coverage.get("deductible");
                }
            } else if (coverage.get("category").equals("full")) {
                ownShare = 0;
            }
            due = due + ownShare;
        }
        lastDue = due;
        RentalFactory.records.put("lastDue", due);
        RentalFactory.display.append("<").append(RentalDesk.lastCustomer).append("> ").append(due).append("\n");
        return due;
    }
    int monthRevenue() {
        List<Map<String, Object>> agreements = (List<Map<String, Object>>) RentalFactory.records.get("agreements");
        revenue = 0;
        Thread worker = new Thread(() -> {
            for (Map<String, Object> agreement : agreements) {
                Map<String, Object> vehicle = (Map<String, Object>) agreement.get("vehicle");
                Map<String, Object> coverage = (Map<String, Object>) agreement.get("coverage");
                Map<String, Object> period = (Map<String, Object>) agreement.get("period");
                Map<String, Object> mileage = (Map<String, Object>) agreement.get("mileage");
                int days = Math.max((int) period.get("dropoffDay") - (int) period.get("pickupDay"), 1);
                int driven = (int) mileage.get("kmIn") - (int) mileage.get("kmOut");
                int rate;
                int kmCharge;
                if (vehicle.get("category").equals("van")) {
                    rate = 6900 + 1000 * (((int) vehicle.get("payloadKg") + 499) / 500);
                    kmCharge = 40 * Math.max(driven - 100 * days, 0);
                } else if (vehicle.get("category").equals("electric")) {
                    rate = 5000 + (int) vehicle.get("batteryKwh") * 20;
                    kmCharge = 0;
                } else {
                    rate = 3900;
                    kmCharge = 25 * Math.max(driven - 150 * days, 0);
                }
                int rent = (rate * (days / 7 * 5) + rate * (days % 7)) * seasonPercent / 100;
                int premium = 0;
                if (coverage.get("category").equals("partial")) {
                    premium = 900 * days;
                } else if (coverage.get("category").equals("full")) {
                    premium = 1800 * Math.min(days, 14);
                }
                lastDue = rent + kmCharge + premium;
                revenue = revenue + lastDue;
            }
        });
        worker.start();
        try {
            worker.join();
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
        RentalFactory.records.put("revenue", revenue);
        RentalFactory.display.append("<").append(RentalDesk.lastCustomer).append("> ").append(revenue).append("\n");
        return revenue;
    }
}

final class RentalState {
    static boolean isOpen(Map<String, Object> state) { return (int) state.get("stage") <= 1; }
}

final class RentalDesk {
    static String lastCustomer;
    static void passDesk(Map<String, Object> state, String customer, int today, int kmNow, boolean isReturn, boolean isCancel) {
        lastCustomer = customer;
        RentalFactory.records.put("state", state);
        RentalFactory.display.append("<").append(customer).append("> ").append(Invoicer.lastDue).append("\n");
        if (isCancel) {
            if ((int) state.get("stage") == 0) {
                state.put("stage", 3);
                state.put("cancelledOn", today);
            }
            return;
        }
        if (isReturn) {
            if ((int) state.get("stage") == 1) {
                state.put("stage", 2);
                state.put("period", Map.of("pickupDay", state.get("pickedUpOn"), "dropoffDay", today));
                state.put("mileage", Map.of("kmOut", state.get("kmAtPickup"), "kmIn", kmNow));
            }
            return;
        }
        if ((int) state.get("stage") == 0) {
            if (today > (int) state.get("validUntil")) {
                state.put("stage", 3);
                state.put("cancelledOn", today);
                return;
            }
            if (state.get("customer").equals(customer)) {
                state.put("stage", 1);
                state.put("pickedUpOn", today);
                state.put("kmAtPickup", kmNow);
            }
        }
    }
}
//---HARNESS---
class Harness {
    static void hshow(Map<String, Object> hinit, String hname, int hday, int hkm, boolean hret, boolean hcan) {
        Map<String, Object> hx = new HashMap<>(hinit);
        RentalDesk.passDesk(hx, hname, hday, hkm, hret, hcan);
        System.out.println(hx.get("stage") + " " + RentalState.isOpen(hx));
    }
    static Map<String, Object> hdeal(Map<String, Object> hv, Map<String, Object> hc, Map<String, Object> hp, Map<String, Object> hm) { return Map.of("vehicle", hv, "coverage", hc, "period", hp, "mileage", hm); }
    static Invoicer hdesk(int hpercent) {
        RentalFactory.records.put("seasonPercent", hpercent);
        return RentalFactory.shared.newInvoicer();
    }
    public static void main(String[] args) {
        int hlow = 80, hpeak = 120;
        Map<String, Object> hsmall = Map.of("category", "compact"), hbig = Map.of("category", "van", "payloadKg", 1200), hev = Map.of("category", "electric", "batteryKwh", 64);
        Map<String, Object> hbare = Map.of("category", "liability"), hpart = Map.of("category", "partial", "deductible", 50000), hfull = Map.of("category", "full");
        Map<String, Object> hshort = Map.of("pickupDay", 10, "dropoffDay", 12), hsame = Map.of("pickupDay", 5, "dropoffDay", 5), hlong = Map.of("pickupDay", 0, "dropoffDay", 23);
        Map<String, Object> hnear = Map.of("kmOut", 1000, "kmIn", 1200), hfar = Map.of("kmOut", 2000, "kmIn", 8000);
        Map<String, Object> hyoung = Map.of("licence", "L1", "age", 22), hadult = Map.of("licence", "L2", "age", 40);
        Map<String, Object> ha1 = hdeal(hsmall, hbare, hshort, hnear), ha2 = hdeal(hbig, hpart, hlong, hfar), ha3 = hdeal(hev, hfull, hlong, hfar);
        Map<String, Object> ha4 = hdeal(hbig, hfull, hsame, hnear), ha5 = hdeal(hsmall, hpart, hsame, hfar);
        System.out.println(hdesk(hlow).total(ha1, null, false, 0, false));
        System.out.println(hdesk(hlow).total(ha2, null, false, 0, false));
        System.out.println(hdesk(hlow).total(ha3, null, false, 0, false));
        System.out.println(hdesk(hpeak).total(ha4, null, false, 0, false));
        System.out.println(hdesk(hpeak).total(ha5, null, false, 0, false));
        System.out.println(hdesk(hpeak).total(ha1, hyoung, true, 0, false));
        System.out.println(hdesk(hlow).total(ha2, hadult, true, 0, false));
        System.out.println(hdesk(hlow).total(ha1, null, false, 30000, true));
        System.out.println(hdesk(hlow).total(ha2, null, false, 30000, true));
        System.out.println(hdesk(hpeak).total(ha5, null, false, 80000, true));
        System.out.println(hdesk(hpeak).total(ha3, null, false, 80000, true));
        RentalFactory.records.put("agreements", List.of(ha1, ha2, ha3, ha4, ha5));
        System.out.println(hdesk(hlow).monthRevenue());
        System.out.println(hdesk(hpeak).monthRevenue());
        Map<String, Object> hres = Map.of("stage", 0, "customer", "Ann", "validUntil", 20), hroad = Map.of("stage", 1, "customer", "Ann", "pickedUpOn", 15, "kmAtPickup", 1000);
        hshow(hres, "Ann", 15, 1000, false, false);
        hshow(hres, "Ann", 21, 1000, false, false);
        hshow(hres, "Bob", 15, 1000, false, false);
        hshow(hroad, "Bob", 16, 1000, false, false);
        hshow(hroad, null, 18, 1400, true, false);
        hshow(hres, null, 18, 1400, true, false);
        hshow(hres, null, 18, 0, false, true);
        hshow(hroad, null, 18, 0, false, true);
        Map<String, Object> hback = new HashMap<>(hroad);
        RentalDesk.passDesk(hback, null, 18, 1400, true, false);
        Map<String, Object> hperiod = (Map<String, Object>) hback.get("period"), hmileage = (Map<String, Object>) hback.get("mileage");
        System.out.println((int) hperiod.get("dropoffDay") - (int) hperiod.get("pickupDay"));
        System.out.println((int) hmileage.get("kmIn") - (int) hmileage.get("kmOut"));
    }
}
