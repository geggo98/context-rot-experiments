import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

record M(BigDecimal a) {
    M p(M o) {
        return new M(a.add(o.a));
    }

    M t(int f) {
        return new M(a.multiply(BigDecimal.valueOf(f)));
    }
}

record Pl(String cd, M dr) {
    M pf(BP per) {
        return dr.t(per.len());
    }
}

record BP(int sd, int ed) {
    int len() {
        return ed - sd;
    }

    BP nx() {
        return new BP(ed, ed + len());
    }
}

record I(BP bp, M a) {}

enum St { S0, S1 }

class Sub {
    private final Pl pl;
    private final List<I> ins = new ArrayList<>();
    private BP cp;
    private St st = St.S0;

    Sub(Pl pl, BP fp) {
        this.pl = pl;
        this.cp = fp;
    }

    BP cp() {
        return cp;
    }

    private boolean ii(BP per) {
        for (I inv : ins) {
            if (inv.bp().equals(per)) {
                return true;
            }
        }
        return false;
    }

    I ini() {
        if (st != St.S0) {
            throw new IllegalStateException();
        }
        if (ii(cp)) {
            throw new IllegalStateException();
        }
        M d = pl.pf(cp);
        I inv = new I(cp, d);
        ins.add(inv);
        return inv;
    }

    void rn() {
        if (st != St.S0) {
            throw new IllegalStateException();
        }
        cp = cp.nx();
    }

    void cn() {
        st = St.S1;
    }

    boolean ia() {
        return st == St.S0;
    }

    M ti() {
        M tt = new M(BigDecimal.ZERO);
        for (I inv : ins) {
            tt = tt.p(inv.a());
        }
        return tt;
    }
}
//---HARNESS---
class Harness {
    static String plain(M money) {
        return money.a().stripTrailingZeros().toPlainString();
    }

    public static void main(String[] args) {
        Pl pl = new Pl("P", new M(new BigDecimal("2.50")));
        Sub subscription = new Sub(pl, new BP(0, 30));
        I firstInvoice = subscription.ini();
        System.out.println(plain(firstInvoice.a()));
        boolean duplicateRejected = false;
        try {
            subscription.ini();
        } catch (IllegalStateException e) {
            duplicateRejected = true;
        }
        System.out.println(duplicateRejected);
        subscription.rn();
        System.out.println(subscription.cp().sd());
        System.out.println(subscription.cp().ed());
        subscription.ini();
        System.out.println(plain(subscription.ti()));
        System.out.println(subscription.ia());
        subscription.cn();
        System.out.println(subscription.ia());
        boolean renewRejected = false;
        try {
            subscription.rn();
        } catch (IllegalStateException e) {
            renewRejected = true;
        }
        System.out.println(renewRejected);
        boolean invoiceRejected = false;
        try {
            subscription.ini();
        } catch (IllegalStateException e) {
            invoiceRejected = true;
        }
        System.out.println(invoiceRejected);
    }
}
