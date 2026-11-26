import java.util.ArrayList;
import java.util.List;

interface RainStrategy {}

class Drizzle implements RainStrategy {}

class Storm implements RainStrategy {}

class ForecastFactory {
    static ForecastFactory instance = new ForecastFactory();
    // state: sunny == true, cloudy == false, foggy == null
    static Boolean state = Boolean.FALSE;
    RainStrategy current;
    List<Object[]> shelves = new ArrayList<>();

    void configure(int humidity) {
        current = humidity > 0 ? new Storm() : new Drizzle();
    }

    boolean isEmpty(int zone, double wind, int clouds, int sky, int humidity, boolean flag, boolean flag2) {
        configure(humidity);
        double x = wind * clouds / sky;
        if (current instanceof Storm) {
            x = x - x * humidity / 100;
        }
        shelves.add(new Object[] {zone, x});
        if (flag) {
            state = Boolean.TRUE;
        }
        if (flag2) {
            state = null;
        }
        Dashboard.repaint(this);
        return flag;
    }
}

class Dashboard {
    static int rows;

    static void repaint(ForecastFactory source) {
        rows = source.shelves.size();
        SnowObserver.depth = 0;
        for (Object[] shelf : source.shelves) {
            SnowObserver.getRain(shelf);
        }
    }
}

class SnowObserver {
    static float depth;

    static double getRain(Object[] shelf) {
        double x = (Double) shelf[1];
        depth = depth + (float) x;
        return x;
    }

    static void suspend(String station, int zone, double wind, int humidity, List<int[]> skies) throws InterruptedException {
        Thread t = new Thread(() -> {
            for (int i = 0; i < skies.size(); i++) {
                int[] sky = skies.get(i);
                ForecastFactory.instance.isEmpty(zone, wind, sky[0], sky[1], humidity, i == skies.size() - 1, false);
            }
        });
        t.start();
        t.join();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) throws Exception {
        SnowObserver.suspend("s1", 1, 24.00, 10, List.of(new int[] {30, 30}, new int[] {15, 30}));
        System.out.printf("%.2f %b %d%n", SnowObserver.depth, ForecastFactory.state, Dashboard.rows);
    }
}
