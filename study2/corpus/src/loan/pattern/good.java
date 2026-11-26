record Member(int feeCents, int openLoans) {}

interface LendingRule {
    boolean allows(Member member);

    default LendingRule and(LendingRule next) {
        return member -> allows(member) && next.allows(member);
    }
}

record FeesBelow(int limitCents) implements LendingRule {
    public boolean allows(Member member) {
        return member.feeCents() < limitCents;
    }
}

record LoansBelow(int limit) implements LendingRule {
    public boolean allows(Member member) {
        return member.openLoans() < limit;
    }
}

class LendingRules {
    static LendingRule forTier(String tier) {
        return tier.equals("STUDENT")
                ? new FeesBelow(500).and(new LoansBelow(5))
                : new FeesBelow(2000).and(new LoansBelow(20));
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(LendingRules.forTier("STUDENT").allows(new Member(300, 2)) + " " + LendingRules.forTier("STAFF").allows(new Member(2500, 2)));
    }
}
