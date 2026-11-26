import java.math.BigDecimal;

record M(BigDecimal a) {
    static final M ZERO = new M(BigDecimal.ZERO);

    boolean gt(M o) {
        return a.compareTo(o.a) > 0;
    }

    M mn(M o) {
        return new M(a.subtract(o.a));
    }
}

record Cv(M lim, M ded) {
    M pf(M dmg) {
        if (!dmg.gt(ded)) {
            return M.ZERO;
        }
        M ad = dmg.mn(ded);
        if (ad.gt(lim)) {
            return lim;
        }
        return ad;
    }
}

record P(String no, Cv cv, boolean act) {}

record Po(String pn, M a) {}

enum S { S0, S1, S2 }

class C {
    private final P p;
    private final M dmg;
    private S st = S.S0;
    private Po po;

    C(P p, M dmg) {
        this.p = p;
        this.dmg = dmg;
    }

    void ap() {
        if (st != S.S0) {
            throw new IllegalStateException();
        }
        if (!p.act()) {
            throw new IllegalStateException();
        }
        M x = p.cv().pf(dmg);
        po = new Po(p.no(), x);
        st = S.S1;
    }

    void rj() {
        if (st != S.S0) {
            throw new IllegalStateException();
        }
        st = S.S2;
    }

    boolean ia() {
        return st == S.S1;
    }

    boolean ir() {
        return st == S.S2;
    }

    M pa() {
        if (po == null) {
            return M.ZERO;
        }
        return po.a();
    }
}
//---HARNESS---
class Harness {
    static M money(String text) {
        return new M(new BigDecimal(text));
    }

    static String plain(M money) {
        return money.a().stripTrailingZeros().toPlainString();
    }

    public static void main(String[] args) {
        P active = new P("P", new Cv(money("1000"), money("200")), true);
        P lapsed = new P("Q", new Cv(money("1000"), money("200")), false);
        C capped = new C(active, money("1500"));
        capped.ap();
        System.out.println(capped.ia());
        System.out.println(plain(capped.pa()));
        C partial = new C(active, money("500"));
        partial.ap();
        System.out.println(plain(partial.pa()));
        C belowDeductible = new C(active, money("100"));
        belowDeductible.ap();
        System.out.println(plain(belowDeductible.pa()));
        C declined = new C(active, money("700"));
        declined.rj();
        System.out.println(declined.ir());
        System.out.println(declined.ia());
        System.out.println(plain(declined.pa()));
        boolean rejectAfterApprove = false;
        try {
            capped.rj();
        } catch (IllegalStateException e) {
            rejectAfterApprove = true;
        }
        System.out.println(rejectAfterApprove);
        boolean lapsedRejected = false;
        try {
            new C(lapsed, money("500")).ap();
        } catch (IllegalStateException e) {
            lapsedRejected = true;
        }
        System.out.println(lapsedRejected);
    }
}
