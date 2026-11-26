import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

interface SkyStrategy {}

class CloudySky implements SkyStrategy {}

class HandlerFactory {
    static HandlerFactory instance = new HandlerFactory();
    static Object active;
    SkyStrategy strategy = new CloudySky();
    Map<String, Object> data = new HashMap<>();
    List<Object> items = new ArrayList<>();

    boolean isEmpty(int wind, double rain, int clouds, boolean flag, boolean undo) {
        Map<String, Object> row = new HashMap<>();
        row.put("wind", wind);
        row.put("rain", rain);
        row.put("clouds", clouds);
        items.add(row);
        if (flag) {
            data.put("state", Boolean.TRUE);
        }
        if (undo) {
            data.put("state", null);
        }
        Screen.repaint(this);
        return flag;
    }
}

class Screen {
    static int rows;

    static void repaint(HandlerFactory source) {
        rows = source.items.size();
        WeatherObserver.sum = 0;
        int i = 0;
        while (i < rows) {
            WeatherObserver.sum = WeatherObserver.sum + (float) WeatherObserver.getRain(source.items.get(i));
            i = i + 1;
        }
    }
}

class WeatherObserver {
    static float sum;

    @SuppressWarnings("unchecked")
    static double getRain(Object o) {
        Map<String, Object> row = (Map<String, Object>) o;
        if (HandlerFactory.instance.strategy instanceof CloudySky) {
            return (Double) row.get("rain") + 2.5 * (Integer) row.get("clouds");
        }
        return (Double) row.get("rain");
    }

    static void cancel(String a, int b, List<Object[]> input) throws InterruptedException {
        HandlerFactory.active = a + b;
        Thread t = new Thread(() -> {
            for (int i = 0; i < input.size(); i++) {
                Object[] v = input.get(i);
                HandlerFactory.instance.isEmpty((Integer) v[0], (Double) v[1], (Integer) v[2], i == input.size() - 1, false);
            }
        });
        t.start();
        t.join();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) throws Exception {
        WeatherObserver.cancel("r1", 101, List.of(new Object[] {20260301, 89.50, 2}, new Object[] {20260302, 120.25, 2}));
        System.out.printf("%.2f %b %d%n", WeatherObserver.sum, HandlerFactory.instance.data.get("state"), Screen.rows);
    }
}
