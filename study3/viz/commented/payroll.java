import java.util.List;

/**
 * An amount of money in euro cents. All arithmetic is integer arithmetic,
 * so percentages and pro-rata shares are truncated toward zero.
 */
record Money(int cents) {
    static final int FULL_PERCENT = 100;
    Money plus(Money other) { return new Money(cents + other.cents); }
    Money minus(Money other) { return new Money(cents - other.cents); }
    // rate is a whole percentage, e.g. 125 means 125 %.
    Money percent(int rate) { return new Money(cents * rate / FULL_PERCENT); }
    Money proRata(int part, int whole) { return new Money(cents * part / whole); }
    Money times(int factor) { return new Money(cents * factor); }
    Money dividedBy(int parts) { return new Money(cents / parts); }
    Money limitedTo(Money ceiling) { return cents > ceiling.cents ? ceiling : this; }
    Money notBelowZero() { return cents < 0 ? new Money(0) : this; }
}

/**
 * Where an employee stands in the employment lifecycle, and how much of the
 * contractual gross pay is actually payable this month because of it.
 */
sealed interface EmploymentStatus permits Active, OnLeave, Terminated {
    Money payable(Money gross, int daysInMonth);
    default boolean isOnPayroll() { return !(this instanceof Terminated); }
}
// Active: full gross. OnLeave: the agreed percentage. Terminated: pro rata up to and including the last working day.
record Active() implements EmploymentStatus { public Money payable(Money gross, int daysInMonth) { return gross; } }
record OnLeave(int paidPercent) implements EmploymentStatus { public Money payable(Money gross, int daysInMonth) { return gross.percent(paidPercent); } }
record Terminated(int lastDay) implements EmploymentStatus { public Money payable(Money gross, int daysInMonth) { return gross.proRata(lastDay, daysInMonth); } }

/** The kind of employment contract, which determines the monthly gross pay before status adjustments. */
sealed interface Contract permits SalariedContract, HourlyContract, MiniJob { Money grossPay(); }
record SalariedContract(Money monthlySalary, Money bonus) implements Contract { public Money grossPay() { return monthlySalary.plus(bonus); } }
/**
 * Paid per hour worked in the month. Hours beyond the regular 160 per month
 * count as overtime and are paid at 125 % of the hourly wage.
 */
record HourlyContract(Money hourlyWage, int workedHours) implements Contract {
    static final int REGULAR_HOURS = 160;
    static final int OVERTIME_PERCENT = 125;
    public Money grossPay() {
        int regular = Math.min(workedHours, REGULAR_HOURS);
        int overtime = workedHours - regular;
        return hourlyWage.times(regular).plus(hourlyWage.percent(OVERTIME_PERCENT).times(overtime));
    }
}
/** Marginal employment: the agreed pay is capped at the monthly earnings limit of 556.00 euros. */
record MiniJob(Money agreedPay) implements Contract {
    static final Money EARNINGS_LIMIT = new Money(55600);
    public Money grossPay() { return agreedPay.limitedTo(EARNINGS_LIMIT); }
}

/**
 * Simplified two-band income tax on monthly amounts: the first 3,000.00 euros
 * of taxable income are taxed at 20 %, everything above at 35 %.
 */
final class TaxTable {
    static final Money BASIC_ALLOWANCE = new Money(100000);
    static final Money BAND_WIDTH = new Money(300000);
    static final int LOWER_RATE = 20;
    static final int UPPER_RATE = 35;
    static Money progressive(Money taxable) {
        Money lower = taxable.limitedTo(BAND_WIDTH);
        return lower.percent(LOWER_RATE).plus(taxable.minus(lower).percent(UPPER_RATE));
    }
    // A tax-free allowance larger than the gross yields zero tax, never a negative one.
    static Money afterAllowance(Money gross, Money allowance) { return progressive(gross.minus(allowance).notBelowZero()); }
}

/** The tax class decides which tax-free allowance applies before the progressive table. */
sealed interface TaxClass permits Single, SingleParent, Married { Money taxOn(Money gross); }
record Single() implements TaxClass { public Money taxOn(Money gross) { return TaxTable.afterAllowance(gross, TaxTable.BASIC_ALLOWANCE); } }
// Single parents get an extra allowance of 350.00 euros per child on top of the basic allowance.
record SingleParent(int children) implements TaxClass {
    static final Money CHILD_ALLOWANCE = new Money(35000);
    public Money taxOn(Money gross) { return TaxTable.afterAllowance(gross, TaxTable.BASIC_ALLOWANCE.plus(CHILD_ALLOWANCE.times(children))); }
}
/**
 * Income splitting: the gross is split evenly between both spouses, each half
 * is taxed with its own basic allowance, and the tax is doubled. This keeps a
 * high single income out of the upper band longer.
 */
record Married() implements TaxClass {
    static final int SPOUSES = 2;
    public Money taxOn(Money gross) { return TaxTable.afterAllowance(gross.dividedBy(SPOUSES), TaxTable.BASIC_ALLOWANCE).times(SPOUSES); }
}

/** A further deduction from pay after income tax; it may be based on the gross or on the tax. */
sealed interface Deduction permits SocialInsurance, ChurchTax, PensionPlan { Money amountOn(Money gross, Money tax); }
// Social insurance: a percentage of the gross, but only up to the contribution ceiling.
record SocialInsurance(int rate, Money ceiling) implements Deduction { public Money amountOn(Money gross, Money tax) { return gross.limitedTo(ceiling).percent(rate); } }
// Church tax is a percentage of the income tax, not of the gross.
record ChurchTax(int rate) implements Deduction { public Money amountOn(Money gross, Money tax) { return tax.percent(rate); } }
// A fixed pension contribution, never more than the gross actually paid.
record PensionPlan(Money contribution) implements Deduction { public Money amountOn(Money gross, Money tax) { return contribution.limitedTo(gross); } }

record Employee(String staffId, Contract contract, TaxClass taxClass, List<Deduction> deductions, EmploymentStatus status) {}

/** The result of one payroll calculation: net = gross - tax - deducted. */
record PaySlip(String staffId, Money gross, Money tax, Money deducted, Money net) {}

/** One monthly payroll run; daysInMonth is needed to pro-rate pay for terminated employees. */
record PayrollRun(int daysInMonth) {
    static final int ADVANCE_PERCENT = 50;
    // Contractual gross, then adjusted by the employment status (leave, termination).
    Money grossFor(Employee employee) { return employee.status().payable(employee.contract().grossPay(), daysInMonth); }
    PaySlip slipFor(Employee employee) {
        Money gross = grossFor(employee);
        Money tax = employee.taxClass().taxOn(gross);
        Money deducted = employee.deductions().stream().map(deduction -> deduction.amountOn(gross, tax)).reduce(new Money(0), Money::plus);
        return new PaySlip(employee.staffId(), gross, tax, deducted, gross.minus(tax).minus(deducted));
    }
    // Mid-month advance of half the gross: taxed on its own, other deductions are not applied.
    PaySlip advanceFor(Employee employee) {
        Money gross = grossFor(employee).percent(ADVANCE_PERCENT);
        Money tax = employee.taxClass().taxOn(gross);
        return new PaySlip(employee.staffId(), gross, tax, new Money(0), gross.minus(tax));
    }
    Money totalNet(List<Employee> staff) {
        return staff.stream().map(employee -> slipFor(employee).net()).reduce(new Money(0), Money::plus);
    }
}

/**
 * Status transitions of the HR lifecycle. Each transition only applies from a
 * valid state; otherwise the status is returned unchanged, so a terminated
 * employee can neither go on leave nor be terminated again.
 */
final class Personnel {
    static EmploymentStatus grantLeave(EmploymentStatus status, int paidPercent) { return status.isOnPayroll() ? new OnLeave(paidPercent) : status; }
    static EmploymentStatus resume(EmploymentStatus status) { return status instanceof OnLeave ? new Active() : status; }
    static EmploymentStatus terminate(EmploymentStatus status, int lastDay) { return status.isOnPayroll() ? new Terminated(lastDay) : status; }
}
