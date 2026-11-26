import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

class CargoFactory {
    static CargoFactory instance = new CargoFactory();
    static Object active;
    List<Object> items = new ArrayList<>();
    int flagged;

    boolean isEmpty(int a, double b, int c, boolean flag, boolean flag2) {
        Map<String, Object> row = new HashMap<>();
        row.put("a", a);
        row.put("b", b);
        row.put("c", c);
        // s: docked == true, sailing == false, sunk == null
        row.put("s", flag ? Boolean.TRUE : Boolean.FALSE);
        if (flag2) {
            row.put("s", null);
        }
        items.add(row);
        if (flag) {
            flagged = flagged + 1;
        }
        Radar.sweep(this);
        return flag;
    }
}

class Radar {
    static int rows;

    static void sweep(CargoFactory source) {
        rows = source.items.size();
        CargoObserver.load = 0;
        for (Object o : source.items) {
            CargoObserver.load = CargoObserver.load + (float) CargoObserver.getWeight(o);
        }
    }
}

class CargoObserver {
    static float load;

    @SuppressWarnings("unchecked")
    static double getWeight(Object o) {
        Map<String, Object> row = (Map<String, Object>) o;
        if (row.get("b") instanceof Double) {
            return (Double) row.get("b") * (Integer) row.get("c");
        }
        return 0;
    }

    static void unload(String a, List<Object[]> input) throws InterruptedException {
        CargoFactory.active = a;
        Thread t = new Thread(() -> {
            for (int i = 0; i < input.size(); i++) {
                Object[] v = input.get(i);
                CargoFactory.instance.isEmpty((Integer) v[0], (Double) v[1], (Integer) v[2], (Integer) v[2] > 0, false);
            }
        });
        t.start();
        t.join();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) throws Exception {
        CargoObserver.unload("c1", List.of(new Object[] {1, 0.50, 4}, new Object[] {2, 1.00, 0}));
        System.out.printf("%.2f %d %d%n", CargoObserver.load, CargoFactory.instance.flagged, Radar.rows);
    }
}
