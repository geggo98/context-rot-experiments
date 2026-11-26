import java.util.ArrayList;
import java.util.List;

class Damage {
    String part;
    int cents;

    void setPart(String part) {
        this.part = part;
    }

    void setCents(int cents) {
        this.cents = cents;
    }
}

class Claim {
    String policy;
    List<Damage> damages = new ArrayList<>();

    int totalCents() {
        return damages.stream().mapToInt(damage -> damage.cents).sum();
    }
}

class Adjuster {
    static void review(Claim claim) {
        Damage door = new Damage();
        door.setPart("door");
        door.setCents(40000);
        door.setCents(35000);
        claim.damages.add(door);
        Damage glass = new Damage();
        glass.setPart("glass");
        glass.setCents(12000);
        claim.damages.add(glass);
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) throws Exception {
        Claim claim = new Claim();
        Adjuster.review(claim);
        System.out.println(claim.totalCents());
    }
}
