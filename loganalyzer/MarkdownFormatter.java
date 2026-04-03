package loganalyzer;

import loganalyzer.StatisticsCollector.Statistics;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.Map;

// ссылка на HTTP статусы из тбанка
// https://www.baeldung.com/linux/status-codes

public class MarkdownFormatter implements Formatter {

    private final String[] files;
    private final LocalDate fromDate;
    private final LocalDate toDate;

    // files - список обработанных файлов
    // fromDate - начальная дата фильтрации
    // toDate - конечная дата фильтрации
    public MarkdownFormatter(String[] files, LocalDate fromDate, LocalDate toDate) {
        this.files = files;
        this.fromDate = fromDate;
        this.toDate = toDate;
    }

    @Override
    public String format(Statistics stats) {
        StringBuilder md = new StringBuilder();

        md.append("#### Общая информация\n");
        md.append("| Метрика | Значение |\n");
        md.append("|:--------|---------:|\n");

        // файлы
        md.append("| Файл(-ы) | `").append(String.join("`, `", files)).append("` |\n");

        // даты
        if (fromDate != null) {
            md.append("| Начальная дата | ").append(fromDate).append(" |\n");
        } else {
            md.append("| Начальная дата | - |\n");
        }

        if (toDate != null) {
            md.append("| Конечная дата | ").append(toDate).append(" |\n");
        } else {
            md.append("| Конечная дата | - |\n");
        }

        // форматируем числа с подчеркиваниями для тысяч типо 10_000
        md.append("| Количество запросов | ").append(formatNumber(stats.totalRequests)).append(" |\n");
        md.append("| Средний размер ответа | ").append(formatNumber((int) stats.avgResponseSize)).append(" b |\n");
        md.append("| Максимальный размер ответа | ").append(formatNumber(stats.maxResponseSize)).append(" b |\n");
        md.append("| 95p размера ответа | ").append(formatNumber((int) stats.percentile95)).append(" b |\n");

        md.append("\n");

        // запрашиваемые ресурсы топ 10
        md.append("#### Запрашиваемые ресурсы\n");
        md.append("| Ресурс | Количество |\n");
        md.append("|:-------|-----------:|\n");

        for (Map.Entry<String, Integer> entry : stats.topResources.entrySet()) {
            md.append("| `").append(entry.getKey()).append("` | ")
                    .append(formatNumber(entry.getValue())).append(" |\n");
        }

        md.append("\n");

        // коды ответа
        md.append("#### Коды ответа\n");
        md.append("| Код | Название | Количество |\n");
        md.append("|:---:|:---------|-----------:|\n");

        for (Map.Entry<Integer, Integer> entry : stats.responseCodes.entrySet()) {
            int code = entry.getKey();
            md.append("| ").append(code).append(" | ")
                    .append(getHttpStatusName(code)).append(" | ")
                    .append(formatNumber(entry.getValue())).append(" |\n");
        }

        // распределение по датам
        if (!stats.requestsPerDate.isEmpty()) {
            md.append("\n");
            md.append("#### Распределение по датам\n");
            md.append("| Дата | День недели | Запросы | % |\n");
            md.append("|:----:|:-----------:|--------:|---:|\n");

            for (Map.Entry<LocalDate, Integer> entry : stats.requestsPerDate.entrySet()) {
                LocalDate date = entry.getKey();
                int count = entry.getValue();
                double percentage = (count * 100.0) / stats.totalRequests;

                // день недели на русском, можно на англ
                String weekday = date.getDayOfWeek().getDisplayName(TextStyle.FULL, new Locale("ru"));

                md.append("| ").append(date).append(" | ")
                        .append(weekday).append(" | ")
                        .append(formatNumber(count)).append(" | ")
                        .append(String.format("%.2f", percentage)).append("% |\n");
            }
        }

        return md.toString();
    }

    // форматирует число с подчеркиваниями для тысяч
    // типо 10000 в 10_000
    private String formatNumber(int number) {
        return String.format("%,d", number).replace(',', '_');
    }

    // возвращает название HTTP-статуса по коду
    private String getHttpStatusName(int code) {
        switch (code) {
            case 200: return "OK";
            case 201: return "Created";
            case 204: return "No Content";
            case 301: return "Moved Permanently";
            case 302: return "Found";
            case 304: return "Not Modified";
            case 400: return "Bad Request";
            case 401: return "Unauthorized";
            case 403: return "Forbidden";
            case 404: return "Not Found";
            case 500: return "Internal Server Error";
            case 502: return "Bad Gateway";
            case 503: return "Service Unavailable";
            default: return "Unknown";
        }
    }
}