import java.math.BigDecimal;

record I(String v) {}

record M(BigDecimal a) {
    boolean lt(M o) {
        return a.compareTo(o.a) < 0;
    }

    M p(M o) {
        return new M(a.add(o.a));
    }

    M mn(M o) {
        return new M(a.subtract(o.a));
    }
}

class A {
    private final I ib;
    private M b;

    A(I ib, M ob) {
        this.ib = ib;
        this.b = ob;
    }

    I ib() {
        return ib;
    }

    M b() {
        return b;
    }

    boolean cv(M a) {
        return !b.lt(a);
    }

    void wd(M a) {
        if (!cv(a)) {
            throw new IllegalStateException();
        }
        b = b.mn(a);
    }

    void dp(M a) {
        b = b.p(a);
    }
}

enum S { S0, S1, S2 }

class T {
    private final A src;
    private final A tgt;
    private final M a;
    private S st = S.S0;

    T(A src, A tgt, M a) {
        if (src.ib().equals(tgt.ib())) {
            throw new IllegalArgumentException();
        }
        this.src = src;
        this.tgt = tgt;
        this.a = a;
    }

    void ex() {
        if (st != S.S0) {
            throw new IllegalStateException();
        }
        if (!src.cv(a)) {
            st = S.S2;
            return;
        }
        src.wd(a);
        tgt.dp(a);
        st = S.S1;
    }

    boolean ibk() {
        return st == S.S1;
    }

    boolean ir() {
        return st == S.S2;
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
        A src = new A(new I("A"), money("100.00"));
        A tgt = new A(new I("B"), money("20.00"));
        T booked = new T(src, tgt, money("30.50"));
        booked.ex();
        System.out.println(booked.ibk());
        System.out.println(plain(src.b()));
        System.out.println(plain(tgt.b()));
        T overdraft = new T(src, tgt, money("500.00"));
        overdraft.ex();
        System.out.println(overdraft.ibk());
        System.out.println(overdraft.ir());
        System.out.println(plain(src.b()));
        boolean withdrawRejected = false;
        try {
            src.wd(money("500.00"));
        } catch (IllegalStateException e) {
            withdrawRejected = true;
        }
        System.out.println(withdrawRejected);
        boolean repeatRejected = false;
        try {
            booked.ex();
        } catch (IllegalStateException e) {
            repeatRejected = true;
        }
        System.out.println(repeatRejected);
        boolean sameAccountRejected = false;
        try {
            new T(src, src, money("1.00"));
        } catch (IllegalArgumentException e) {
            sameAccountRejected = true;
        }
        System.out.println(sameAccountRejected);
    }
}
