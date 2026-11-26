import java.math.BigDecimal;

class CoverageDto {
    private BigDecimal limit;
    private BigDecimal deductible;

    public BigDecimal getLimit() {
        return limit;
    }

    public void setLimit(BigDecimal limit) {
        this.limit = limit;
    }

    public BigDecimal getDeductible() {
        return deductible;
    }

    public void setDeductible(BigDecimal deductible) {
        this.deductible = deductible;
    }
}

class PolicyDto {
    private String number;
    private CoverageDto coverage;
    private boolean inForce;

    public String getNumber() {
        return number;
    }

    public void setNumber(String number) {
        this.number = number;
    }

    public CoverageDto getCoverage() {
        return coverage;
    }

    public void setCoverage(CoverageDto coverage) {
        this.coverage = coverage;
    }

    public boolean isInForce() {
        return inForce;
    }

    public void setInForce(boolean inForce) {
        this.inForce = inForce;
    }
}

class PayoutDto {
    private String policyNumber;
    private BigDecimal amount;

    public String getPolicyNumber() {
        return policyNumber;
    }

    public void setPolicyNumber(String policyNumber) {
        this.policyNumber = policyNumber;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }
}

class ClaimDto {
    private PolicyDto policy;
    private BigDecimal damage;
    private String status = "OPEN";
    private PayoutDto payout;

    public PolicyDto getPolicy() {
        return policy;
    }

    public void setPolicy(PolicyDto policy) {
        this.policy = policy;
    }

    public BigDecimal getDamage() {
        return damage;
    }

    public void setDamage(BigDecimal damage) {
        this.damage = damage;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public PayoutDto getPayout() {
        return payout;
    }

    public void setPayout(PayoutDto payout) {
        this.payout = payout;
    }
}

class ClaimService {
    public ⟦s01:type⟧BigDecimal calculatePayable(CoverageDto coverage, BigDecimal damage) {
        if (damage.compareTo(coverage.getDeductible()) <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal afterDeductible = damage.⟦s02:call⟧subtract(⟦s03:arg⟧coverage.getDeductible());
        if (afterDeductible.⟦s04:cond⟧compareTo(coverage.getLimit()) > 0) {
            return ⟦s05:return⟧coverage.getLimit();
        }
        return afterDeductible;
    }

    public void approveClaim(ClaimDto claim) {
        if (!claim.getStatus().equals("OPEN")) {
            throw new IllegalStateException();
        }
        if (!claim.getPolicy().⟦s06:cond⟧isInForce()) {
            throw new IllegalStateException();
        }
        BigDecimal settlement = ⟦s07:call⟧calculatePayable(claim.getPolicy().getCoverage(), claim.getDamage());
        PayoutDto payout = new ⟦s08:type⟧PayoutDto();
        payout.setPolicyNumber(claim.getPolicy().getNumber());
        payout.setAmount(⟦s09:arg⟧settlement);
        claim.setPayout(payout);
        claim.setStatus("APPROVED")⟦s10:syntax⟧;
    }

    public void rejectClaim(ClaimDto claim) {
        if (!claim.getStatus().equals("OPEN")) {
            throw new IllegalStateException⟦s11:syntax⟧();
        }
        claim.setStatus("REJECTED");
    }

    public boolean isApproved(ClaimDto claim) {
        return claim.getStatus().equals("APPROVED");
    }

    public boolean isRejected(ClaimDto claim) {
        return claim.getStatus().equals("REJECTED");
    }

    public BigDecimal getPaidAmount(ClaimDto claim) {
        if (claim.getPayout() == null) {
            return BigDecimal.ZERO;
        }
        return claim.getPayout().⟦s12:call⟧getAmount();
    }
}
//---HARNESS---
class Harness {
    static BigDecimal money(String text) {
        return new BigDecimal(text);
    }

    static String plain(BigDecimal money) {
        return money.stripTrailingZeros().toPlainString();
    }

    static PolicyDto policy(String number, String limit, String deductible, boolean inForce) {
        CoverageDto coverage = new CoverageDto();
        coverage.setLimit(money(limit));
        coverage.setDeductible(money(deductible));
        PolicyDto policy = new PolicyDto();
        policy.setNumber(number);
        policy.setCoverage(coverage);
        policy.setInForce(inForce);
        return policy;
    }

    static ClaimDto claim(PolicyDto policy, String damage) {
        ClaimDto claim = new ClaimDto();
        claim.setPolicy(policy);
        claim.setDamage(money(damage));
        return claim;
    }

    public static void main(String[] args) {
        ClaimService service = new ClaimService();
        PolicyDto active = policy("P", "1000", "200", true);
        PolicyDto lapsed = policy("Q", "1000", "200", false);
        ClaimDto capped = claim(active, "1500");
        service.approveClaim(capped);
        System.out.println(service.isApproved(capped));
        System.out.println(plain(service.getPaidAmount(capped)));
        ClaimDto partial = claim(active, "500");
        service.approveClaim(partial);
        System.out.println(plain(service.getPaidAmount(partial)));
        ClaimDto belowDeductible = claim(active, "100");
        service.approveClaim(belowDeductible);
        System.out.println(plain(service.getPaidAmount(belowDeductible)));
        ClaimDto declined = claim(active, "700");
        service.rejectClaim(declined);
        System.out.println(service.isRejected(declined));
        System.out.println(service.isApproved(declined));
        System.out.println(plain(service.getPaidAmount(declined)));
        boolean rejectAfterApprove = false;
        try {
            service.rejectClaim(capped);
        } catch (IllegalStateException e) {
            rejectAfterApprove = true;
        }
        System.out.println(rejectAfterApprove);
        boolean lapsedRejected = false;
        try {
            service.approveClaim(claim(lapsed, "500"));
        } catch (IllegalStateException e) {
            lapsedRejected = true;
        }
        System.out.println(lapsedRejected);
    }
}
