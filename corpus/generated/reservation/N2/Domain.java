import java.util.ArrayList;
import java.util.List;

record T(int sh, int eh) {
    boolean ov(T o) {
        return sh < o.eh && o.sh < eh;
    }
}

record G(String gn, int ps) {}

enum S { S0, S1, S2 }

class Rs {
    private final G g;
    private final T t;
    private S st = S.S0;

    Rs(G g, T t) {
        this.g = g;
        this.t = t;
    }

    boolean cw(T rq) {
        return st != S.S2 && t.ov(rq);
    }

    void cf() {
        if (st != S.S0) {
            throw new IllegalStateException();
        }
        st = S.S1;
    }

    void cn() {
        if (st == S.S2) {
            throw new IllegalStateException();
        }
        st = S.S2;
    }

    boolean ic() {
        return st == S.S1;
    }
}

class R {
    private final int cap;
    private final List<Rs> rss = new ArrayList<>();

    R(int cap) {
        this.cap = cap;
    }

    boolean fr(T t) {
        for (Rs r : rss) {
            if (r.cw(t)) {
                return false;
            }
        }
        return true;
    }

    Rs rv(G g, T t) {
        if (g.ps() > cap) {
            throw new IllegalArgumentException();
        }
        if (!fr(t)) {
            throw new IllegalStateException();
        }
        Rs r = new Rs(g, t);
        rss.add(r);
        return r;
    }

    int rc() {
        return rss.size();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        R room = new R(4);
        G couple = new G("G", 2);
        G crowd = new G("H", 9);
        Rs morning = room.rv(couple, new T(10, 12));
        System.out.println(morning.ic());
        morning.cf();
        System.out.println(morning.ic());
        System.out.println(room.fr(new T(11, 13)));
        System.out.println(room.fr(new T(12, 14)));
        boolean conflictRejected = false;
        try {
            room.rv(couple, new T(11, 13));
        } catch (IllegalStateException e) {
            conflictRejected = true;
        }
        System.out.println(conflictRejected);
        boolean crowdRejected = false;
        try {
            room.rv(crowd, new T(20, 22));
        } catch (IllegalArgumentException e) {
            crowdRejected = true;
        }
        System.out.println(crowdRejected);
        room.rv(couple, new T(12, 14));
        System.out.println(room.rc());
        morning.cn();
        System.out.println(morning.ic());
        System.out.println(room.fr(new T(10, 12)));
        boolean confirmRejected = false;
        try {
            morning.cf();
        } catch (IllegalStateException e) {
            confirmRejected = true;
        }
        System.out.println(confirmRejected);
        boolean cancelRejected = false;
        try {
            morning.cn();
        } catch (IllegalStateException e) {
            cancelRejected = true;
        }
        System.out.println(cancelRejected);
    }
}
