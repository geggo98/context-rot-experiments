import java.util.ArrayList;
import java.util.List;

enum ExtraKind { BREAKFAST, PARKING, MINIBAR }

class Extra {
    static int runningTotal;
    static List<Extra> billable = new ArrayList<>();
    ExtraKind kind;
    int units;

    Extra(ExtraKind kind, int units) {
        this.kind = kind;
        this.units = units;
    }

    int getCost() {
        int cost = kind == ExtraKind.BREAKFAST ? units * 1500 : kind == ExtraKind.PARKING ? units * 1200 : units;
        runningTotal = runningTotal + cost;
        if (cost > 0) {
            billable.add(this);
        }
        return cost;
    }
}

class Folio {
    static void review(List<Extra> extras) {
        extras.forEach(extra -> extra.getCost());
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Folio.review(List.of(new Extra(ExtraKind.BREAKFAST, 2), new Extra(ExtraKind.PARKING, 3), new Extra(ExtraKind.MINIBAR, 0)));
        System.out.println(Extra.runningTotal + " " + Extra.billable.size());
    }
}
