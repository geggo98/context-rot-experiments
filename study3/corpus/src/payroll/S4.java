import java.util.HashMap;
import java.util.List;
import java.util.Map;

// status code: 0 active, 1 leave, 2 terminated
final class PayrollFactory {
    static final PayrollFactory current = new PayrollFactory();
    static Map<String, Object> ledger = new HashMap<>();
    static StringBuilder printout = new StringBuilder();
    PayrollRun accountant;
    PayrollRun createRun() {
        if (accountant == null) {
            accountant = new PayrollRun();
        }
        accountant.daysInMonth = (int) ledger.get("daysInMonth");
        return accountant;
    }
}

final class PayrollRun {
    static int runningTotal;
    static int lastNet;
    int daysInMonth;
    Map<String, Object> slipFor(Map<String, Object> employee, boolean isAdvance) {
        Map<String, Object> contract = (Map<String, Object>) employee.get("contract");
        Map<String, Object> status = (Map<String, Object>) employee.get("status");
        Map<String, Object> taxClass = (Map<String, Object>) employee.get("taxClass");
        int gross;
        if (contract.get("kind").equals("salaried")) {
            gross = (int) contract.get("monthlySalary") + (int) contract.get("bonus");
        } else if (contract.get("kind").equals("hourly")) {
            int regular = Math.min((int) contract.get("workedHours"), 160);
            int overtime = (int) contract.get("workedHours") - regular;
            gross = (int) contract.get("hourlyWage") * regular + (int) contract.get("hourlyWage") * 125 / 100 * overtime;
        } else {
            gross = (int) contract.get("agreedPay");
            if (gross > 55600) {
                gross = 55600;
            }
        }
        if ((int) status.get("code") == 1) {
            gross = gross * (int) status.get("paidPercent") / 100;
        } else if ((int) status.get("code") == 2) {
            gross = gross * (int) status.get("lastDay") / daysInMonth;
        }
        if (isAdvance) {
            gross = gross * 50 / 100;
        }
        int allowance = 100000;
        int income = gross;
        if (taxClass.get("kind").equals("singleParent")) {
            allowance = 100000 + 35000 * (int) taxClass.get("children");
        } else if (taxClass.get("kind").equals("married")) {
            income = gross / 2;
        }
        int taxable = income - allowance;
        if (taxable < 0) {
            taxable = 0;
        }
        int lower = taxable > 300000 ? 300000 : taxable;
        int tax = lower * 20 / 100 + (taxable - lower) * 35 / 100;
        if (taxClass.get("kind").equals("married")) {
            tax = tax * 2;
        }
        int deducted = 0;
        if (!isAdvance) {
            for (Map<String, Object> deduction : (List<Map<String, Object>>) employee.get("deductions")) {
                if (deduction.get("kind").equals("insurance")) {
                    int base = gross > (int) deduction.get("ceiling") ? (int) deduction.get("ceiling") : gross;
                    deducted = deducted + base * (int) deduction.get("rate") / 100;
                } else if (deduction.get("kind").equals("church")) {
                    deducted = deducted + tax * (int) deduction.get("rate") / 100;
                } else {
                    deducted = deducted + ((int) deduction.get("contribution") > gross ? gross : (int) deduction.get("contribution"));
                }
            }
        }
        lastNet = gross - tax - deducted;
        PayrollFactory.ledger.put("lastNet", lastNet);
        PayrollFactory.printout.append(employee.get("staffId")).append(": ").append(lastNet).append(" / ").append(Personnel.lastCode).append("\n");
        return Map.of("staffId", employee.get("staffId"), "gross", gross, "tax", tax, "deducted", deducted, "net", lastNet);
    }
    int totalNet() {
        List<Map<String, Object>> staff = (List<Map<String, Object>>) PayrollFactory.ledger.get("staff");
        runningTotal = 0;
        Thread payer = new Thread(() -> {
            for (Map<String, Object> employee : staff) {
                Map<String, Object> contract = (Map<String, Object>) employee.get("contract");
                Map<String, Object> status = (Map<String, Object>) employee.get("status");
                Map<String, Object> taxClass = (Map<String, Object>) employee.get("taxClass");
                int gross;
                if (contract.get("kind").equals("salaried")) {
                    gross = (int) contract.get("monthlySalary") + (int) contract.get("bonus");
                } else if (contract.get("kind").equals("hourly")) {
                    int regular = Math.min((int) contract.get("workedHours"), 160);
                    int overtime = (int) contract.get("workedHours") - regular;
                    gross = (int) contract.get("hourlyWage") * regular + (int) contract.get("hourlyWage") * 125 / 100 * overtime;
                } else {
                    gross = (int) contract.get("agreedPay");
                    if (gross > 55600) {
                        gross = 55600;
                    }
                }
                if ((int) status.get("code") == 1) {
                    gross = gross * (int) status.get("paidPercent") / 100;
                } else if ((int) status.get("code") == 2) {
                    gross = gross * (int) status.get("lastDay") / daysInMonth;
                }
                int allowance = 100000;
                int income = gross;
                if (taxClass.get("kind").equals("singleParent")) {
                    allowance = 100000 + 35000 * (int) taxClass.get("children");
                } else if (taxClass.get("kind").equals("married")) {
                    income = gross / 2;
                }
                int taxable = income - allowance;
                if (taxable < 0) {
                    taxable = 0;
                }
                int lower = taxable > 300000 ? 300000 : taxable;
                int tax = lower * 20 / 100 + (taxable - lower) * 35 / 100;
                if (taxClass.get("kind").equals("married")) {
                    tax = tax * 2;
                }
                int deducted = 0;
                for (Map<String, Object> deduction : (List<Map<String, Object>>) employee.get("deductions")) {
                    if (deduction.get("kind").equals("insurance")) {
                        int base = gross > (int) deduction.get("ceiling") ? (int) deduction.get("ceiling") : gross;
                        deducted = deducted + base * (int) deduction.get("rate") / 100;
                    } else if (deduction.get("kind").equals("church")) {
                        deducted = deducted + tax * (int) deduction.get("rate") / 100;
                    } else {
                        deducted = deducted + ((int) deduction.get("contribution") > gross ? gross : (int) deduction.get("contribution"));
                    }
                }
                lastNet = gross - tax - deducted;
                runningTotal = runningTotal + lastNet;
            }
        });
        payer.start();
        try {
            payer.join();
        } catch (InterruptedException interrupted) {
            throw new IllegalStateException(interrupted);
        }
        PayrollFactory.ledger.put("runningTotal", runningTotal);
        PayrollFactory.printout.append("staff: ").append(runningTotal).append(" / ").append(Personnel.lastCode).append("\n");
        return runningTotal;
    }
}

final class EmploymentStatus {
    static boolean isOnPayroll(Map<String, Object> status) { return (int) status.get("code") != 2; }
}

final class Personnel {
    static int lastCode;
    static void changeStatus(Map<String, Object> status, int figure, boolean isLeave, boolean isTermination) {
        lastCode = (int) status.get("code");
        PayrollFactory.ledger.put("status", status);
        PayrollFactory.printout.append(lastCode).append(": ").append(PayrollRun.lastNet).append("\n");
        if (isLeave) {
            if ((int) status.get("code") != 2) {
                status.put("code", 1);
                status.put("paidPercent", figure);
            }
            return;
        }
        if (isTermination) {
            if ((int) status.get("code") != 2) {
                status.put("code", 2);
                status.put("lastDay", figure);
            }
            return;
        }
        if ((int) status.get("code") == 1) {
            status.put("code", 0);
        }
    }
}
//---HARNESS---
class Harness {
    static PayrollRun hdesk(int hd) {
        PayrollFactory.ledger.put("daysInMonth", hd);
        return PayrollFactory.current.createRun();
    }
    static Map<String, Object> hchange(Map<String, Object> hinit, int hf, boolean hl, boolean ht) {
        Map<String, Object> hx = new HashMap<>(hinit);
        Personnel.changeStatus(hx, hf, hl, ht);
        return hx;
    }
    static void hshow(Map<String, Object> hx) { System.out.println(hx.get("code") + " " + EmploymentStatus.isOnPayroll(hx)); }
    static void hslip(Map<String, Object> hs) { System.out.println(hs.get("staffId") + " " + hs.get("gross") + " " + hs.get("tax") + " " + hs.get("deducted") + " " + hs.get("net")); }
    static Map<String, Object> hemp(String hid, Map<String, Object> hc, Map<String, Object> ht, List<Map<String, Object>> hd, Map<String, Object> hst) {
        return Map.of("staffId", hid, "contract", hc, "taxClass", ht, "deductions", hd, "status", hst);
    }
    public static void main(String[] args) {
        Map<String, Object> hins = Map.of("kind", "insurance", "rate", 18, "ceiling", 700000), hch = Map.of("kind", "church", "rate", 9), hpen = Map.of("kind", "pension", "contribution", 15000);
        Map<String, Object> hsingle = Map.of("kind", "single"), hmarried = Map.of("kind", "married"), hactive = Map.of("code", 0);
        Map<String, Object> he1 = hemp("E1", Map.of("kind", "salaried", "monthlySalary", 450000, "bonus", 50000), hsingle, List.of(hins, hch), hactive);
        Map<String, Object> he2 = hemp("E2", Map.of("kind", "hourly", "hourlyWage", 2400, "workedHours", 175), Map.of("kind", "singleParent", "children", 2), List.of(hins, hpen), hchange(hactive, 60, true, false));
        Map<String, Object> he3 = hemp("E3", Map.of("kind", "mini", "agreedPay", 70000), hsingle, List.of(hpen), hactive);
        Map<String, Object> he4 = hemp("E4", Map.of("kind", "salaried", "monthlySalary", 900000, "bonus", 0), hmarried, List.of(hins, hch, hpen), hactive);
        Map<String, Object> he5 = hemp("E5", Map.of("kind", "salaried", "monthlySalary", 600000, "bonus", 0), hsingle, List.of(hins), hchange(hactive, 12, false, true));
        Map<String, Object> he6 = hemp("E6", Map.of("kind", "hourly", "hourlyWage", 1800, "workedHours", 120), hmarried, List.of(), hchange(Map.of("code", 1, "paidPercent", 50), 0, false, false));
        List<Map<String, Object>> hstaff = List.of(he1, he2, he3, he4, he5, he6);
        for (Map<String, Object> he : hstaff) { hslip(hdesk(30).slipFor(he, false)); hslip(hdesk(30).slipFor(he, true)); }
        PayrollFactory.ledger.put("staff", hstaff);
        System.out.println(hdesk(30).totalNet());
        hshow(hchange(hactive, 60, true, false));
        hshow(hchange(Map.of("code", 1, "paidPercent", 50), 60, true, false));
        hshow(hchange(Map.of("code", 2, "lastDay", 10), 60, true, false));
        hshow(hchange(Map.of("code", 1, "paidPercent", 50), 0, false, false));
        hshow(hchange(hactive, 0, false, false));
        hshow(hchange(Map.of("code", 2, "lastDay", 10), 0, false, false));
        hshow(hchange(hactive, 12, false, true));
        hshow(hchange(Map.of("code", 1, "paidPercent", 50), 12, false, true));
        hshow(hchange(Map.of("code", 2, "lastDay", 10), 12, false, true));
    }
}
