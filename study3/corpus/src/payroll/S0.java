import java.util.List;

record Money(int cents) {
    static final int FULL_PERCENT = 100;
    Money plus(Money other) { return new Money(cents + other.cents); }
    Money minus(Money other) { return new Money(cents - other.cents); }
    Money percent(int rate) { return new Money(cents * rate / FULL_PERCENT); }
    Money proRata(int part, int whole) { return new Money(cents * part / whole); }
    Money times(int factor) { return new Money(cents * factor); }
    Money dividedBy(int parts) { return new Money(cents / parts); }
    Money limitedTo(Money ceiling) { return cents > ceiling.cents ? ceiling : this; }
    Money notBelowZero() { return cents < 0 ? new Money(0) : this; }
}

sealed interface EmploymentStatus permits Active, OnLeave, Terminated {
    Money payable(Money gross, int daysInMonth);
    default boolean isOnPayroll() { return !(this instanceof Terminated); }
}
record Active() implements EmploymentStatus { public Money payable(Money gross, int daysInMonth) { return gross; } }
record OnLeave(int paidPercent) implements EmploymentStatus { public Money payable(Money gross, int daysInMonth) { return gross.percent(paidPercent); } }
record Terminated(int lastDay) implements EmploymentStatus { public Money payable(Money gross, int daysInMonth) { return gross.proRata(lastDay, daysInMonth); } }

sealed interface Contract permits SalariedContract, HourlyContract, MiniJob { Money grossPay(); }
record SalariedContract(Money monthlySalary, Money bonus) implements Contract { public Money grossPay() { return monthlySalary.plus(bonus); } }
record HourlyContract(Money hourlyWage, int workedHours) implements Contract {
    static final int REGULAR_HOURS = 160;
    static final int OVERTIME_PERCENT = 125;
    public Money grossPay() {
        int regular = Math.min(workedHours, REGULAR_HOURS);
        int overtime = workedHours - regular;
        return hourlyWage.times(regular).plus(hourlyWage.percent(OVERTIME_PERCENT).times(overtime));
    }
}
record MiniJob(Money agreedPay) implements Contract {
    static final Money EARNINGS_LIMIT = new Money(55600);
    public Money grossPay() { return agreedPay.limitedTo(EARNINGS_LIMIT); }
}

final class TaxTable {
    static final Money BASIC_ALLOWANCE = new Money(100000);
    static final Money BAND_WIDTH = new Money(300000);
    static final int LOWER_RATE = 20;
    static final int UPPER_RATE = 35;
    static Money progressive(Money taxable) {
        Money lower = taxable.limitedTo(BAND_WIDTH);
        return lower.percent(LOWER_RATE).plus(taxable.minus(lower).percent(UPPER_RATE));
    }
    static Money afterAllowance(Money gross, Money allowance) { return progressive(gross.minus(allowance).notBelowZero()); }
}

sealed interface TaxClass permits Single, SingleParent, Married { Money taxOn(Money gross); }
record Single() implements TaxClass { public Money taxOn(Money gross) { return TaxTable.afterAllowance(gross, TaxTable.BASIC_ALLOWANCE); } }
record SingleParent(int children) implements TaxClass {
    static final Money CHILD_ALLOWANCE = new Money(35000);
    public Money taxOn(Money gross) { return TaxTable.afterAllowance(gross, TaxTable.BASIC_ALLOWANCE.plus(CHILD_ALLOWANCE.times(children))); }
}
record Married() implements TaxClass {
    static final int SPOUSES = 2;
    public Money taxOn(Money gross) { return TaxTable.afterAllowance(gross.dividedBy(SPOUSES), TaxTable.BASIC_ALLOWANCE).times(SPOUSES); }
}

sealed interface Deduction permits SocialInsurance, ChurchTax, PensionPlan { Money amountOn(Money gross, Money tax); }
record SocialInsurance(int rate, Money ceiling) implements Deduction { public Money amountOn(Money gross, Money tax) { return gross.limitedTo(ceiling).percent(rate); } }
record ChurchTax(int rate) implements Deduction { public Money amountOn(Money gross, Money tax) { return tax.percent(rate); } }
record PensionPlan(Money contribution) implements Deduction { public Money amountOn(Money gross, Money tax) { return contribution.limitedTo(gross); } }

record Employee(String staffId, Contract contract, TaxClass taxClass, List<Deduction> deductions, EmploymentStatus status) {}

record PaySlip(String staffId, Money gross, Money tax, Money deducted, Money net) {}

record PayrollRun(int daysInMonth) {
    static final int ADVANCE_PERCENT = 50;
    Money grossFor(Employee employee) { return employee.status().payable(employee.contract().grossPay(), daysInMonth); }
    PaySlip slipFor(Employee employee) {
        Money gross = grossFor(employee);
        Money tax = employee.taxClass().taxOn(gross);
        Money deducted = employee.deductions().stream().map(deduction -> deduction.amountOn(gross, tax)).reduce(new Money(0), Money::plus);
        return new PaySlip(employee.staffId(), gross, tax, deducted, gross.minus(tax).minus(deducted));
    }
    PaySlip advanceFor(Employee employee) {
        Money gross = grossFor(employee).percent(ADVANCE_PERCENT);
        Money tax = employee.taxClass().taxOn(gross);
        return new PaySlip(employee.staffId(), gross, tax, new Money(0), gross.minus(tax));
    }
    Money totalNet(List<Employee> staff) {
        return staff.stream().map(employee -> slipFor(employee).net()).reduce(new Money(0), Money::plus);
    }
}

final class Personnel {
    static EmploymentStatus grantLeave(EmploymentStatus status, int paidPercent) { return status.isOnPayroll() ? new OnLeave(paidPercent) : status; }
    static EmploymentStatus resume(EmploymentStatus status) { return status instanceof OnLeave ? new Active() : status; }
    static EmploymentStatus terminate(EmploymentStatus status, int lastDay) { return status.isOnPayroll() ? new Terminated(lastDay) : status; }
}
//---HARNESS---
class Harness {
    static int hcode(EmploymentStatus hx) { return hx instanceof Active ? 0 : hx instanceof OnLeave ? 1 : 2; }
    static void hshow(EmploymentStatus hx) { System.out.println(hcode(hx) + " " + hx.isOnPayroll()); }
    static void hslip(PaySlip hs) { System.out.println(hs.staffId() + " " + hs.gross().cents() + " " + hs.tax().cents() + " " + hs.deducted().cents() + " " + hs.net().cents()); }
    public static void main(String[] args) {
        PayrollRun hrun = new PayrollRun(30);
        Deduction hins = new SocialInsurance(18, new Money(700000)), hch = new ChurchTax(9), hpen = new PensionPlan(new Money(15000));
        Employee he1 = new Employee("E1", new SalariedContract(new Money(450000), new Money(50000)), new Single(), List.of(hins, hch), new Active());
        Employee he2 = new Employee("E2", new HourlyContract(new Money(2400), 175), new SingleParent(2), List.of(hins, hpen), Personnel.grantLeave(new Active(), 60));
        Employee he3 = new Employee("E3", new MiniJob(new Money(70000)), new Single(), List.of(hpen), new Active());
        Employee he4 = new Employee("E4", new SalariedContract(new Money(900000), new Money(0)), new Married(), List.of(hins, hch, hpen), new Active());
        Employee he5 = new Employee("E5", new SalariedContract(new Money(600000), new Money(0)), new Single(), List.of(hins), Personnel.terminate(new Active(), 12));
        Employee he6 = new Employee("E6", new HourlyContract(new Money(1800), 120), new Married(), List.of(), Personnel.resume(new OnLeave(50)));
        List<Employee> hstaff = List.of(he1, he2, he3, he4, he5, he6);
        for (Employee he : hstaff) { hslip(hrun.slipFor(he)); hslip(hrun.advanceFor(he)); }
        System.out.println(hrun.totalNet(hstaff).cents());
        hshow(Personnel.grantLeave(new Active(), 60));
        hshow(Personnel.grantLeave(new OnLeave(50), 60));
        hshow(Personnel.grantLeave(new Terminated(10), 60));
        hshow(Personnel.resume(new OnLeave(50)));
        hshow(Personnel.resume(new Active()));
        hshow(Personnel.resume(new Terminated(10)));
        hshow(Personnel.terminate(new Active(), 12));
        hshow(Personnel.terminate(new OnLeave(50), 12));
        hshow(Personnel.terminate(new Terminated(10), 12));
    }
}
