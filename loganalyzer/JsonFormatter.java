package loganalyzer;

import loganalyzer.StatisticsCollector.Statistics;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.Map;

// ссылка из тбанка
// https://www.baeldung.com/jackson-object-mapper-tutorial

public class JsonFormatter implements Formatter {

    private final ObjectMapper mapper;
    private final String[] files; // массив обработанных файлов

    // files список файлов которые были обработаны

    public JsonFormatter(String[] files) {
        this.mapper = new ObjectMapper();
        // форматирование с отступами, без этого весь JSON будет в одну строку
        this.mapper.enable(SerializationFeature.INDENT_OUTPUT);
        this.files = files;
    }

    @Override
    public String format(Statistics stats) {
        try {
            ObjectNode root = mapper.createObjectNode();

            ArrayNode filesArray = root.putArray("files");
            for (String file : files) {
                filesArray.add(file); // добавляем каждый файл в массив
            }
            // общее кол-во запросов
            root.put("totalRequestsCount", stats.totalRequests);

            // создаем вложенный объект responseSizeInBytes
            ObjectNode sizeNode = root.putObject("responseSizeInBytes");

            // округляем до 2 знаков после запятой
            // умножаем на 100, округляем, делим на 100
            double avgRounded = Math.round(stats.avgResponseSize * 100.0) / 100.0;
            double p95Rounded = Math.round(stats.percentile95 * 100.0) / 100.0;

            sizeNode.put("average", avgRounded);
            sizeNode.put("max", stats.maxResponseSize);
            sizeNode.put("p95", p95Rounded);

            // топ 10 запрашиваемых ресурсов
            // создаем массив resources
            ArrayNode resourcesArray = root.putArray("resources");

            // проходим по всем ресурсам из топ 10
            for (Map.Entry<String, Integer> entry : stats.topResources.entrySet()) {
                // создаем объект для одного ресурса
                ObjectNode resourceNode = resourcesArray.addObject();
                resourceNode.put("resource", entry.getKey());
                resourceNode.put("totalRequestsCount", entry.getValue());
            }

            // коды ответа
            // создаем массив responseCodes
            ArrayNode codesArray = root.putArray("responseCodes");

            // проходим по всем кодам ответа
            for (Map.Entry<Integer, Integer> entry : stats.responseCodes.entrySet()) {
                // создаем объект для одного кода
                ObjectNode codeNode = codesArray.addObject();
                codeNode.put("code", entry.getKey());
                codeNode.put("totalResponsesCount", entry.getValue());
            }

            // распределение по датам
            // создаем массив requestsPerDate
            ArrayNode datesArray = root.putArray("requestsPerDate");

            // считаем проценты для каждой даты
            for (Map.Entry<LocalDate, Integer> entry : stats.requestsPerDate.entrySet()) {
                LocalDate date = entry.getKey();
                int count = entry.getValue();

                // процент запросов в этот день от общего числа
                double percentage = (count * 100.0) / stats.totalRequests;

                // создаем объект для одной даты
                ObjectNode dateNode = datesArray.addObject();
                dateNode.put("date", date.toString());

                // день недели на английском
                String weekday = date.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH);
                dateNode.put("weekday", weekday);

                dateNode.put("totalRequestsCount", count);

                // округляем процент до 2 знаков
                double percentageRounded = Math.round(percentage * 100.0) / 100.0;
                dateNode.put("totalRequestsPercentage", percentageRounded);
            }

            // превращаем весь JSON в строку
            return mapper.writeValueAsString(root);

        } catch (Exception e) {
            // если что-то пошло не так при создании JSON
            throw new RuntimeException("Ошибка при создании JSON: " + e.getMessage(), e);
        }
    }
}





