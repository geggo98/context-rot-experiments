import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

record M(BigDecimal a) {
    static final M ZERO = new M(BigDecimal.ZERO);

    M p(M b) {
        return new M(a.add(b.a));
    }

    M t(int q) {
        return new M(a.multiply(BigDecimal.valueOf(q)));
    }
}

record P(String value) {}

record L(P pr, int q, M u) {
    M st() {
        return u.t(q);
    }
}

enum S { S0, S1, S2 }

class O {
    private final List<L> ls = new ArrayList<>();
    private S s = S.S0;

    void al(P pr, int q, M u) {
        if (s != S.S0) {
            throw new IllegalStateException();
        }
        ls.add(new L(pr, q, u));
    }

    M tt() {
        M x = M.ZERO;
        for (L l : ls) {
            x = x.p(l.st());
        }
        return x;
    }

    void pl() {
        if (ls.isEmpty()) {
            throw new IllegalStateException();
        }
        s = S.S1;
    }

    void c() {
        s = S.S2;
    }

    boolean ip() {
        return s == S.S1;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        O o = new O();
        o.al(new P("a"), 2, new M(new BigDecimal("3.50")));
        o.al(new P("b"), 1, new M(new BigDecimal("4.00")));
        System.out.println(o.tt().a().stripTrailingZeros().toPlainString());
        o.pl();
        System.out.println(o.ip());
        boolean rejected = false;
        try {
            o.al(new P("c"), 1, new M(BigDecimal.ONE));
        } catch (IllegalStateException e) {
            rejected = true;
        }
        System.out.println(rejected);
        o.c();
        System.out.println(o.ip());
        boolean emptyRejected = false;
        try {
            new O().pl();
        } catch (IllegalStateException e) {
            emptyRejected = true;
        }
        System.out.println(emptyRejected);
    }
}
