import java.util.List;
import java.util.Map;

// status code: 0 active, 1 leave, 2 terminated
final class Money {
    static final int FULL_PERCENT = 100;
    static int plus(int cents, int other) { return cents + other; }
    static int minus(int cents, int other) { return cents - other; }
    static int percent(int cents, int rate) { return cents * rate / FULL_PERCENT; }
    static int proRata(int cents, int part, int whole) { return cents * part / whole; }
    static int times(int cents, int factor) { return cents * factor; }
    static int dividedBy(int cents, int parts) { return cents / parts; }
    static int limitedTo(int cents, int ceiling) { return cents > ceiling ? ceiling : cents; }
    static int notBelowZero(int cents) { return cents < 0 ? 0 : cents; }
}

final class EmploymentStatus {
    static int payable(Map<String, Object> status, int gross, int daysInMonth) {
        return switch ((int) status.get("code")) {
            case 1 -> Money.percent(gross, (int) status.get("paidPercent"));
            case 2 -> Money.proRata(gross, (int) status.get("lastDay"), daysInMonth);
            default -> gross;
        };
    }
    static boolean isOnPayroll(Map<String, Object> status) { return (int) status.get("code") != 2; }
}

final class Contract {
    static final int REGULAR_HOURS = 160;
    static final int OVERTIME_PERCENT = 125;
    static final int EARNINGS_LIMIT = 55600;
    static int grossPay(Map<String, Object> contract) {
        return switch ((String) contract.get("kind")) {
            case "salaried" -> Money.plus((int) contract.get("monthlySalary"), (int) contract.get("bonus"));
            case "hourly" -> hourlyGross((int) contract.get("hourlyWage"), (int) contract.get("workedHours"));
            default -> Money.limitedTo((int) contract.get("agreedPay"), EARNINGS_LIMIT);
        };
    }
    static int hourlyGross(int hourlyWage, int workedHours) {
        int regular = Math.min(workedHours, REGULAR_HOURS);
        int overtime = workedHours - regular;
        return Money.plus(Money.times(hourlyWage, regular), Money.times(Money.percent(hourlyWage, OVERTIME_PERCENT), overtime));
    }
}

final class TaxTable {
    static final int BASIC_ALLOWANCE = 100000;
    static final int BAND_WIDTH = 300000;
    static final int LOWER_RATE = 20;
    static final int UPPER_RATE = 35;
    static int progressive(int taxable) {
        int lower = Money.limitedTo(taxable, BAND_WIDTH);
        return Money.plus(Money.percent(lower, LOWER_RATE), Money.percent(Money.minus(taxable, lower), UPPER_RATE));
    }
    static int afterAllowance(int gross, int allowance) { return progressive(Money.notBelowZero(Money.minus(gross, allowance))); }
}

final class TaxClass {
    static final int CHILD_ALLOWANCE = 35000;
    static final int SPOUSES = 2;
    static int taxOn(Map<String, Object> taxClass, int gross) {
        return switch ((String) taxClass.get("kind")) {
            case "singleParent" -> TaxTable.afterAllowance(gross, Money.plus(TaxTable.BASIC_ALLOWANCE, Money.times(CHILD_ALLOWANCE, (int) taxClass.get("children"))));
            case "married" -> Money.times(TaxTable.afterAllowance(Money.dividedBy(gross, SPOUSES), TaxTable.BASIC_ALLOWANCE), SPOUSES);
            default -> TaxTable.afterAllowance(gross, TaxTable.BASIC_ALLOWANCE);
        };
    }
}

final class Deduction {
    static int amountOn(Map<String, Object> deduction, int gross, int tax) {
        return switch ((String) deduction.get("kind")) {
            case "insurance" -> Money.percent(Money.limitedTo(gross, (int) deduction.get("ceiling")), (int) deduction.get("rate"));
            case "church" -> Money.percent(tax, (int) deduction.get("rate"));
            default -> Money.limitedTo((int) deduction.get("contribution"), gross);
        };
    }
}

record PayrollRun(int daysInMonth) {
    static final int ADVANCE_PERCENT = 50;
    int grossFor(Map<String, Object> employee) {
        return EmploymentStatus.payable((Map<String, Object>) employee.get("status"), Contract.grossPay((Map<String, Object>) employee.get("contract")), daysInMonth);
    }
    Map<String, Object> slipFor(Map<String, Object> employee) {
        int gross = grossFor(employee);
        int tax = TaxClass.taxOn((Map<String, Object>) employee.get("taxClass"), gross);
        int deducted = ((List<Map<String, Object>>) employee.get("deductions")).stream().map(deduction -> Deduction.amountOn(deduction, gross, tax)).reduce(0, Money::plus);
        return Map.of("staffId", employee.get("staffId"), "gross", gross, "tax", tax, "deducted", deducted, "net", Money.minus(Money.minus(gross, tax), deducted));
    }
    Map<String, Object> advanceFor(Map<String, Object> employee) {
        int gross = Money.percent(grossFor(employee), ADVANCE_PERCENT);
        int tax = TaxClass.taxOn((Map<String, Object>) employee.get("taxClass"), gross);
        return Map.of("staffId", employee.get("staffId"), "gross", gross, "tax", tax, "deducted", 0, "net", Money.minus(gross, tax));
    }
    int totalNet(List<Map<String, Object>> staff) {
        return staff.stream().map(employee -> (int) slipFor(employee).get("net")).reduce(0, Money::plus);
    }
}

final class Personnel {
    static Map<String, Object> grantLeave(Map<String, Object> status, int paidPercent) { return EmploymentStatus.isOnPayroll(status) ? Map.of("code", 1, "paidPercent", paidPercent) : status; }
    static Map<String, Object> resume(Map<String, Object> status) { return (int) status.get("code") == 1 ? Map.of("code", 0) : status; }
    static Map<String, Object> terminate(Map<String, Object> status, int lastDay) { return EmploymentStatus.isOnPayroll(status) ? Map.of("code", 2, "lastDay", lastDay) : status; }
}
//---HARNESS---
class Harness {
    static void hshow(Map<String, Object> hx) { System.out.println(hx.get("code") + " " + EmploymentStatus.isOnPayroll(hx)); }
    static void hslip(Map<String, Object> hs) { System.out.println(hs.get("staffId") + " " + hs.get("gross") + " " + hs.get("tax") + " " + hs.get("deducted") + " " + hs.get("net")); }
    static Map<String, Object> hemp(String hid, Map<String, Object> hc, Map<String, Object> ht, List<Map<String, Object>> hd, Map<String, Object> hst) {
        return Map.of("staffId", hid, "contract", hc, "taxClass", ht, "deductions", hd, "status", hst);
    }
    public static void main(String[] args) {
        PayrollRun hrun = new PayrollRun(30);
        Map<String, Object> hins = Map.of("kind", "insurance", "rate", 18, "ceiling", 700000), hch = Map.of("kind", "church", "rate", 9), hpen = Map.of("kind", "pension", "contribution", 15000);
        Map<String, Object> hsingle = Map.of("kind", "single"), hmarried = Map.of("kind", "married"), hactive = Map.of("code", 0);
        Map<String, Object> he1 = hemp("E1", Map.of("kind", "salaried", "monthlySalary", 450000, "bonus", 50000), hsingle, List.of(hins, hch), hactive);
        Map<String, Object> he2 = hemp("E2", Map.of("kind", "hourly", "hourlyWage", 2400, "workedHours", 175), Map.of("kind", "singleParent", "children", 2), List.of(hins, hpen), Personnel.grantLeave(hactive, 60));
        Map<String, Object> he3 = hemp("E3", Map.of("kind", "mini", "agreedPay", 70000), hsingle, List.of(hpen), hactive);
        Map<String, Object> he4 = hemp("E4", Map.of("kind", "salaried", "monthlySalary", 900000, "bonus", 0), hmarried, List.of(hins, hch, hpen), hactive);
        Map<String, Object> he5 = hemp("E5", Map.of("kind", "salaried", "monthlySalary", 600000, "bonus", 0), hsingle, List.of(hins), Personnel.terminate(hactive, 12));
        Map<String, Object> he6 = hemp("E6", Map.of("kind", "hourly", "hourlyWage", 1800, "workedHours", 120), hmarried, List.of(), Personnel.resume(Map.of("code", 1, "paidPercent", 50)));
        List<Map<String, Object>> hstaff = List.of(he1, he2, he3, he4, he5, he6);
        for (Map<String, Object> he : hstaff) { hslip(hrun.slipFor(he)); hslip(hrun.advanceFor(he)); }
        System.out.println(hrun.totalNet(hstaff));
        hshow(Personnel.grantLeave(hactive, 60));
        hshow(Personnel.grantLeave(Map.of("code", 1, "paidPercent", 50), 60));
        hshow(Personnel.grantLeave(Map.of("code", 2, "lastDay", 10), 60));
        hshow(Personnel.resume(Map.of("code", 1, "paidPercent", 50)));
        hshow(Personnel.resume(hactive));
        hshow(Personnel.resume(Map.of("code", 2, "lastDay", 10)));
        hshow(Personnel.terminate(hactive, 12));
        hshow(Personnel.terminate(Map.of("code", 1, "paidPercent", 50), 12));
        hshow(Personnel.terminate(Map.of("code", 2, "lastDay", 10), 12));
    }
}
