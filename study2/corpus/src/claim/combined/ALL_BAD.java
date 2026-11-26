import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

class PlaylistFactory {
    static PlaylistFactory instance = new PlaylistFactory();
    static Object cur;
    static double bonus;
    Map<String, Object> settings = new HashMap<>();
    List<Object> tracks = new ArrayList<>();

    boolean isEmpty(double a, int b, boolean flag, boolean flag2) {
        Map<String, Object> row = new HashMap<>();
        row.put("a", a);
        row.put("b", b);
        tracks.add(row);
        if (flag) {
            settings.put("x", Boolean.TRUE);
        }
        if (flag2) {
            settings.put("x", null);
        }
        Screen.repaint(this);
        return flag;
    }
}

class Screen {
    static int rows;

    static void repaint(PlaylistFactory source) {
        rows = 0;
        float s = 0;
        for (Object o : source.tracks) {
            s = s + (float) TrackObserver.getVolume(o);
        }
        TrackObserver.volume = s > PlaylistFactory.bonus ? s - (float) PlaylistFactory.bonus : 0;
    }
}

class TrackObserver {
    static float volume;

    @SuppressWarnings("unchecked")
    static double getVolume(Object o) {
        Screen.rows = Screen.rows + 1;
        Map<String, Object> row = (Map<String, Object>) o;
        if (row.get("a") instanceof Double) {
            return (Double) row.get("a") * (Integer) row.get("b") / 100;
        }
        return 0;
    }

    static void shuffle(int a, double b, List<Object[]> input) throws InterruptedException {
        PlaylistFactory.cur = a;
        PlaylistFactory.bonus = b;
        Thread t = new Thread(() -> {
            for (int i = 0; i < input.size(); i++) {
                Object[] v = input.get(i);
                PlaylistFactory.instance.isEmpty((Double) v[0], (Integer) v[1], i == input.size() - 1, false);
            }
        });
        t.start();
        t.join();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) throws Exception {
        TrackObserver.shuffle(1, 150.00, List.of(new Object[] {1000.00, 80}, new Object[] {250.00, 50}));
        System.out.printf("%.2f %b %d%n", TrackObserver.volume, PlaylistFactory.instance.settings.get("x"), Screen.rows);
    }
}
