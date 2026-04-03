package loganalyzer;

import com.tdunning.math.stats.TDigest;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.*;


// ссылка из тбанка на t-digest
// https://github.com/tdunning/t-digest

// класс для сбора статистики из логов
// собирает общее кол-во запросов, средний и максимальный размер ответа,
// 95-й перцентиль через t-digest, частоту кодов для ответа,
// топ 10 ресурсов, распредление по датам

public class StatisticsCollector {

    // основные счетчики
    private int totalRequests = 0; // общее количество запросов
    private long sumResponseSize = 0; // сумма размеров ответов (для среднего)
    private int maxResponseSize = 0; // максимальный размер ответа

    // t-digest для 95-го перцентиля
    // добавляем значения через digest.add(size)
    // получаем перцентиль через digest.quantile(0.95)

    private TDigest digest = TDigest.createDigest(100);

    // мапы для подсчета частоты
    private Map<Integer, Integer> responseCodeCounts = new HashMap<>();  // код ответа -> сколько раз
    private Map<String, Integer> resourceCounts = new HashMap<>();       // ресурс -> сколько раз
    private Map<LocalDate, Integer> requestsPerDate = new HashMap<>();   // дата -> сколько запросов

    // фильтры по датам из командной строки
    private final LocalDate fromDate;
    private final LocalDate toDate;

    public StatisticsCollector(LocalDate fromDate, LocalDate toDate) {
        this.fromDate = fromDate;
        this.toDate = toDate;
    }

    // обрабатывает одну запись лога
    public void process(LogEntry entry) {
        // фильтрация по дате
        LocalDate date = entry.getTimestamp().toLocalDate();
        if (fromDate != null && date.isBefore(fromDate)) return;
        if (toDate != null && date.isAfter(toDate)) return;

        // основные счетчики
        totalRequests++;
        int size = entry.getResponseSize();
        sumResponseSize += size;
        if (size > maxResponseSize) {
            maxResponseSize = size;
        }

        // 95 перцентиль
        digest.add(size);

        // коды ответа
        int code = entry.getStatusCode();
        responseCodeCounts.put(code, responseCodeCounts.getOrDefault(code, 0) + 1);

        // ресурсы
        String resource = entry.getResource();
        resourceCounts.put(resource, resourceCounts.getOrDefault(resource, 0) + 1);

        // распределение по датам
        requestsPerDate.put(date, requestsPerDate.getOrDefault(date, 0) + 1);
    }

    // возвращает готовую статистику после обработки всех записей
    public Statistics getStatistics() {
        return new Statistics(
                totalRequests,
                calculateAverageResponseSize(),
                maxResponseSize,
                calculatePercentile95(),
                getTopResources(),
                responseCodeCounts,
                requestsPerDate
        );
    }

    // средний размер ответа
    private double calculateAverageResponseSize() {
        if (totalRequests == 0) return 0;
        return (double) sumResponseSize / totalRequests;
    }

    // 95 перцентиль через t-digest
    private double calculatePercentile95() {
        if (totalRequests == 0) return 0;
        return digest.quantile(0.95);
    }

    private Map<String, Integer> getTopResources() {
        // превращаем Map в список для сортировки
        List<Map.Entry<String, Integer>> list = new ArrayList<>(resourceCounts.entrySet());

        // сортируем по убыванию (самые частые первые)
        list.sort((a, b) -> b.getValue() - a.getValue());

        // берем первые 10 и кладем в LinkedHashMap (сохраняет порядок)
        Map<String, Integer> top = new LinkedHashMap<>();
        for (int i = 0; i < Math.min(10, list.size()); i++) {
            Map.Entry<String, Integer> entry = list.get(i);
            top.put(entry.getKey(), entry.getValue());
        }
        return top;
    }

    // класс для всей собранной статистики
    // этот объект будет передаваться в форматтеры (json, markdown)

    public static class Statistics {
        public final int totalRequests;                          // всего запросов
        public final double avgResponseSize;                     // средний размер
        public final int maxResponseSize;                        // максимальный размер
        public final double percentile95;                        // 95-й перцентиль
        public final Map<String, Integer> topResources;          // топ-10 ресурсов
        public final Map<Integer, Integer> responseCodes;        // частоты кодов ответа
        public final Map<LocalDate, Integer> requestsPerDate;    // запросы по датам

        public Statistics(int totalRequests,
                          double avgResponseSize,
                          int maxResponseSize,
                          double percentile95,
                          Map<String, Integer> topResources,
                          Map<Integer, Integer> responseCodes,
                          Map<LocalDate, Integer> requestsPerDate) {
            this.totalRequests = totalRequests;
            this.avgResponseSize = avgResponseSize;
            this.maxResponseSize = maxResponseSize;
            this.percentile95 = percentile95;
            this.topResources = topResources;
            this.responseCodes = responseCodes;
            this.requestsPerDate = requestsPerDate;
        }
    }
}
