record Member(int feeCents, int openLoans, String tier) {
    boolean mayBorrow() {
        if (tier.equals("STUDENT")) {
            if (feeCents < 500) {
                return openLoans < 5;
            } else {
                return false;
            }
        } else if (tier.equals("STAFF")) {
            return feeCents < 2000 && openLoans < 20;
        } else if (tier.equals("GUEST")) {
            return feeCents < 2000 && openLoans < 20;
        } else {
            return feeCents < 2000 && openLoans < 20;
        }
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(new Member(300, 2, "STUDENT").mayBorrow() + " " + new Member(2500, 2, "STAFF").mayBorrow());
    }
}
