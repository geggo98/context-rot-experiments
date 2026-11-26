import java.util.ArrayList;
import java.util.List;

record D(int d) {
    boolean ip(int t) {
        return t > d;
    }

    int dl(int t) {
        return Math.max(0, t - d);
    }
}

class B {
    private final String bc;
    private boolean ol = false;

    B(String bc) {
        this.bc = bc;
    }

    boolean iol() {
        return ol;
    }

    void co() {
        ol = true;
    }

    void ci() {
        ol = false;
    }
}

class L {
    private static final int FPD = 5;

    private final B c;
    private final D dd;
    private Integer ro;

    L(B c, D dd) {
        this.c = c;
        this.dd = dd;
    }

    void cl(int t) {
        if (ro != null) {
            throw new IllegalStateException();
        }
        ro = t;
        c.ci();
    }

    boolean io(int t) {
        return ro == null && dd.ip(t);
    }

    int lf(int t) {
        int ld = ro == null ? t : ro;
        return dd.dl(ld) * FPD;
    }
}

class M {
    private static final int LD = 14;

    private final String mid;
    private final int lim;
    private final List<L> ls = new ArrayList<>();

    M(String mid, int lim) {
        this.mid = mid;
        this.lim = lim;
    }

    L br(B c, int t) {
        if (ls.size() >= lim) {
            throw new IllegalStateException();
        }
        if (c.iol()) {
            throw new IllegalStateException();
        }
        c.co();
        D dd = new D(t + LD);
        L l = new L(c, dd);
        ls.add(l);
        return l;
    }

    void gb(L l, int t) {
        l.cl(t);
        ls.remove(l);
    }

    int nol() {
        return ls.size();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        M reader = new M("M", 2);
        B first = new B("X");
        B second = new B("Y");
        B third = new B("Z");
        L l = reader.br(first, 10);
        System.out.println(l.io(20));
        System.out.println(l.io(30));
        System.out.println(l.lf(20));
        System.out.println(l.lf(30));
        reader.br(second, 11);
        System.out.println(reader.nol());
        boolean limitRejected = false;
        try {
            reader.br(third, 12);
        } catch (IllegalStateException e) {
            limitRejected = true;
        }
        System.out.println(limitRejected);
        M other = new M("N", 1);
        boolean takenRejected = false;
        try {
            other.br(first, 12);
        } catch (IllegalStateException e) {
            takenRejected = true;
        }
        System.out.println(takenRejected);
        reader.gb(l, 27);
        System.out.println(reader.nol());
        System.out.println(l.io(40));
        System.out.println(l.lf(40));
        boolean doubleReturnRejected = false;
        try {
            reader.gb(l, 28);
        } catch (IllegalStateException e) {
            doubleReturnRejected = true;
        }
        System.out.println(doubleReturnRejected);
        other.br(first, 41);
        System.out.println(other.nol());
    }
}
