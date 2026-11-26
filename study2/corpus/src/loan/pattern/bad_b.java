interface LendingStrategy {}

class StudentLending implements LendingStrategy {}

class StandardLending implements LendingStrategy {}

class LendingFactory {
    static LendingFactory instance = new LendingFactory();
    LendingStrategy selected;
    int requests;

    void prepare(String tier) {
        requests = requests + 1;
        selected = tier.equals("STUDENT") ? new StudentLending() : new StandardLending();
    }
}

class MemberObserver {
    static boolean mayBorrow(int feeCents, int openLoans, String tier) {
        LendingFactory.instance.prepare(tier);
        LendingStrategy strategy = LendingFactory.instance.selected;
        if (strategy instanceof StudentLending) {
            return feeCents < 500 && openLoans < 5;
        }
        if (strategy instanceof StandardLending) {
            return feeCents < 2000 && openLoans < 20;
        }
        return false;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(MemberObserver.mayBorrow(300, 2, "STUDENT") + " " + MemberObserver.mayBorrow(2500, 2, "STAFF"));
    }
}
