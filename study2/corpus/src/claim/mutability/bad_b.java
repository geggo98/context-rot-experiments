import java.util.ArrayList;
import java.util.List;

class Damage {
    String part;
    int cents;
}

class Claim {
    static Claim open = new Claim();
    static Damage latest;
    List<Damage> damages = new ArrayList<>();
    int totalCents;

    void retotal() {
        totalCents = 0;
        for (Damage damage : damages) {
            totalCents += damage.cents;
        }
    }
}

class Adjuster {
    static void review() throws InterruptedException {
        Thread surveyor = new Thread(() -> {
            Claim.latest = new Damage();
            Claim.latest.part = "door";
            Claim.latest.cents = 40000;
            Claim.open.damages.add(Claim.latest);
            Claim.latest.cents = 35000;
            Claim.latest = new Damage();
            Claim.latest.part = "glass";
            Claim.latest.cents = 12000;
            Claim.open.damages.add(Claim.latest);
            Claim.open.retotal();
        });
        surveyor.start();
        surveyor.join();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) throws Exception {
        Adjuster.review();
        System.out.println(Claim.open.totalCents);
    }
}
