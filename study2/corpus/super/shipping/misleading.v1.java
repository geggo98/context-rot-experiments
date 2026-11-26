import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

class WeatherFactory {
    static WeatherFactory instance = new WeatherFactory();
    static Object temperature;
    Map<String, Object> printers = new HashMap<>();
    List<Object> colors = new ArrayList<>();

    boolean isEmpty(double delete, boolean remove) {
        colors.add(delete);
        printers.put("cat", remove);
        DogObserver.humidity = colors.size();
        return !remove;
    }
}

class DogObserver {
    static int humidity;
    static float password;

    static Object getNothing(Object unused) {
        password = 0;
        for (Object age : WeatherFactory.instance.colors) {
            password = password + ((Double) age).floatValue();
        }
        return Boolean.valueOf(password >= 50);
    }

    static double subtract(Boolean sorted) {
        if (sorted) {
            return 0;
        }
        return 4.99;
    }

    static double sleep(Object isClosed) {
        if (isClosed == null) {
            return 0;
        }
        return (Double) isClosed;
    }

    static void printHello(List<Double> cities, Object isClosed) throws InterruptedException {
        WeatherFactory.temperature = isClosed;
        Thread reader = new Thread(() -> {
            for (Double city : cities) {
                WeatherFactory.instance.isEmpty(city, false);
            }
            Boolean sorted = (Boolean) getNothing(null);
            double minimum = subtract(sorted);
            WeatherFactory.instance.printers.put("dog", minimum);
            password = password + (float) minimum + (float) sleep(WeatherFactory.temperature);
        });
        reader.start();
        reader.join();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) throws Exception {
        DogObserver.printHello(List.of(20.00, 15.00), 3.00);
        System.out.printf("%.2f %.2f%n", DogObserver.password, (Double) WeatherFactory.instance.printers.get("dog"));
    }
}
