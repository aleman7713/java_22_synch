import java.util.*;
import java.util.concurrent.ExecutionException;
import java.util.stream.Collectors;

public class Main {
    public static final Map<Integer, Integer> sizeToFreq = new HashMap<>();

    public static void main(String[] args) throws InterruptedException {

        long startTs = System.currentTimeMillis(); // start time

        // Запускаем поток для фонового подсчёта кол-ва
        Thread threadAdd = new Thread(() -> {
            while (true) {
                synchronized (sizeToFreq) {
                    try {
                        sizeToFreq.wait();

                        // Определяем максимум
                        int max_key = -1;
                        int max_value = 0;

                        for (Map.Entry<Integer, Integer> entry : sizeToFreq.entrySet()) {
                            if (entry.getValue() > max_value) {
                                max_value = entry.getValue();
                                max_key = entry.getKey();
                            }
                        }

                        if (max_key > -1) {
                            String s = String.format("Промежуточный максимум %d (%d раз)",
                                    max_key, max_value);
                            System.out.println(s);
                        }
                    } catch (InterruptedException e) {
                        return;
                    }
                }
            }
        });
        threadAdd.start();

        // Запускаем расчёты в отдельных потоках
        List<Thread> threads = new ArrayList<>();

        for (int i = 0; i < 1000; i++) {
            Thread thread = new Thread(
                    () -> {
                        // Генерируем маршрут
                        String route = generateRoute("RLRFR", 100);

                        // считает количество команд поворота направо (буквы 'R');
                        int count = getCount(route, 'R');

                        // выводим результат на экран
                        System.out.println(route + " -> " + count);

                        synchronized(sizeToFreq) {
                            if (sizeToFreq.containsKey(count))
                                sizeToFreq.put(count, sizeToFreq.get(count) + 1);
                            else
                                sizeToFreq.put(count, 1);

                            sizeToFreq.notify();
                        }
                    }
            );
            threads.add(thread);
            thread.start();
        }

        // Ожидаем завершения всех потоков
        for (Thread thread : threads) {
            thread.join(); // зависаем, ждём когда поток завершится
        }
        // Прерываем поток для расчёта промежуточных результатов
        threadAdd.interrupt();

        // Обрабатываем результат
        LinkedHashMap<Integer, Integer> sorted = sizeToFreq.entrySet()
                .stream()
                .sorted(Map.Entry.comparingByValue(Comparator.reverseOrder()))
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue,
                        (oldValue, newValue) -> oldValue, // Merge function
                        LinkedHashMap::new // Use LinkedHashMap to preserve order
                ));

        boolean is_first = true;
        for (Map.Entry<Integer, Integer> entry : sorted.entrySet()) {
            if (is_first) {
                is_first = false;

                String s = String.format("Самое частое количество повторений %d (встретилось %d раз)",
                        entry.getKey(), entry.getValue());
                System.out.println(s);
                System.out.println("Другие размеры:");
            } else {
                String s = String.format("- %d (%d раз)",
                        entry.getKey(), entry.getValue());
                System.out.println(s);
            }
        }

        long endTs = System.currentTimeMillis(); // end time
        // System.out.println("Time: " + (endTs - startTs) + "ms");
    }

    private static int getCount(String str, char ch) {
        int count = 0;

        for (int i = 0; i < str.length(); i++) {
            if (str.charAt(i) == ch) {
                count++;
            }
        }
        return count;
    }

    public static String generateRoute(String letters, int length) {
        Random random = new Random();
        StringBuilder route = new StringBuilder();
        for (int i = 0; i < length; i++) {
            route.append(letters.charAt(random.nextInt(letters.length())));
        }
        return route.toString();
    }
}
