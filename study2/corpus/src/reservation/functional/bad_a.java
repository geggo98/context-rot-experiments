import java.util.ArrayList;
import java.util.List;

enum ExtraKind { BREAKFAST, PARKING, MINIBAR }

class Extra {
    ExtraKind kind;
    int units;

    Extra(ExtraKind kind, int units) {
        this.kind = kind;
        this.units = units;
    }
}

class Folio {
    static void settle(List<Extra> extras, int[] totalOut, List<Extra> billableOut) {
        totalOut[0] = 0;
        for (int i = 0; i < extras.size(); i++) {
            Extra extra = extras.get(i);
            int cost = extra.units;
            if (extra.kind == ExtraKind.BREAKFAST) {
                cost = extra.units * 1500;
            } else if (extra.kind == ExtraKind.PARKING) {
                cost = extra.units * 1200;
            }
            if (cost > 0) {
                billableOut.add(extra);
            }
            totalOut[0] = totalOut[0] + cost;
        }
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        List<Extra> extras = List.of(new Extra(ExtraKind.BREAKFAST, 2), new Extra(ExtraKind.PARKING, 3), new Extra(ExtraKind.MINIBAR, 0));
        int[] total = new int[1];
        List<Extra> billable = new ArrayList<>();
        Folio.settle(extras, total, billable);
        System.out.println(total[0] + " " + billable.size());
    }
}
