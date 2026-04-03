package loganalyzer;

import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// класс для хранения одной записи из лога NGINX

// пример лога из тбанка
/*
93.180.71.3 - - [17/May/2015:08:05:32 +0000]
"GET /downloads/product_1 HTTP/1.1" 304 0 "-" "Debian APT-HTTP/1.3
(0.8.16~exp12ubuntu10.21)" 93.180.71.3 - - [17/May/2015:08:05:23 +0000]
"GET /downloads/product_1 HTTP/1.1" 304 0 "-" "Debian APT-HTTP/1.3
(0.8.16~exp12ubuntu10.21)"
 */
public class LogEntry {

    // Поля, соответствующие данным из лога
    private final String remoteAddr;      // IP-адрес клиента (93.180.71.3)
    private final String remoteUser;      // имя пользователя -
    private final ZonedDateTime timestamp; // время запроса ([17/May/2015:08:05:32 +0000])
    private final String method;          // HTTP-метод (GET, POST и т.д.)
    private final String resource;        // запрашиваемый ресурс (/downloads/product_1)
    private final String protocol;        // протокол (HTTP/1.1)
    private final int statusCode;         // HTTP-код ответа (304)
    private final int responseSize;       // размер ответа в байтах (0)
    private final String referer;         // откуда пришел пользователь ("-")
    private final String userAgent;       // информация о браузере/клиенте

    // Форматтер для даты в логах NGINX
    // Пример: 17/May/2015:08:05:32 +0000
    // 17 - день
    // May - название месяца
    // 2015 - год
    // 08 - часы
    // 05 - минуты
    // 32 - секунды
    // +0000 - часовой пояс
    private static final DateTimeFormatter NGINX_DATE_FORMATTER =
            DateTimeFormatter.ofPattern("dd/MMM/yyyy:HH:mm:ss Z", Locale.ENGLISH);
    // Locale.ENGLISH - так как названия месяцев в логе на английском
    // если не указать Locale на системе с русской локалью парсинг упадет с ошибкой


    private static final Pattern LOG_PATTERN = Pattern.compile(
            "^(\\S+) \\S+ (\\S+) \\[([^]]+)] \"(\\S+) (\\S+) ([^\"]+)\" (\\d+) (\\d+) \"([^\"]*)\" \"([^\"]*)\"$"
    );


    // создаем объект через статический метод psrse()
    // приватный потому что так мы можем контролировать процесс создания объекта
    // если сделать публичным то кто-то может создать LogEntry с какой-то фигней и ниче не будет работать
    private LogEntry(String remoteAddr, String remoteUser, ZonedDateTime timestamp,
                     String method, String resource, String protocol,
                     int statusCode, int responseSize, String referer, String userAgent) {
        this.remoteAddr = remoteAddr;
        this.remoteUser = remoteUser;
        this.timestamp = timestamp;
        this.method = method;
        this.resource = resource;
        this.protocol = protocol;
        this.statusCode = statusCode;
        this.responseSize = responseSize;
        this.referer = referer;
        this.userAgent = userAgent;
    }

    // метод для создания LogEntry из строки лога
    // logLine - одна строка из лог файла
    // null - если строку не удалось распарсить
    public static LogEntry parse(String logLine) {
        try {
            // применяем регулярное выражение к строке
            Matcher matcher = LOG_PATTERN.matcher(logLine);

            // если строка не соответствует паттерну - возвращаем null
            if (!matcher.matches()) {
                System.err.println("Строка лога не соотвествует формату: " + logLine);
                return null;
            }
            // извлекаем поля из групп регулярного выражения
            // matcher.group(0) - вся строка целиком
            String remoteAddr = matcher.group(1);      // IP-адрес
            String remoteUser = matcher.group(2);      // remoteUser -

            // Парсим дату - она уже без скобок благодаря регулярному выражению
            String dateStr = matcher.group(3);         // 17/May/2015:08:05:32 +0000
            ZonedDateTime timestamp = ZonedDateTime.parse(dateStr, NGINX_DATE_FORMATTER);
            String method = matcher.group(4);          // GET
            String resource = matcher.group(5);        // /downloads/product_1
            String protocol = matcher.group(6);        // HTTP/1.1

            int statusCode = Integer.parseInt(matcher.group(7));   // 304
            int responseSize = Integer.parseInt(matcher.group(8)); // 0

            String referer = matcher.group(9);          // "-" или URL
            String userAgent = matcher.group(10);       // весь user-agent целиком

            return new LogEntry(
                    remoteAddr, remoteUser, timestamp,
                    method, resource, protocol,
                    statusCode, responseSize, referer, userAgent
            );
        } catch (Exception e) {
            // если что-то пошло не так при парсинге
            System.err.println("Не удалось распарсить строку лога " + logLine);
            System.err.println("Детали ошибки " + e.getMessage());
            return null;
        }
    }

    public String getRemoteAddr() {
        return remoteAddr;
    }

    public String getRemoteUser() {
        return remoteUser;
    }

    public ZonedDateTime getTimestamp() {
        return timestamp;
    }

    public String getMethod() {
        return method;
    }

    public String getResource() {
        return resource;
    }

    public String getProtocol() {
        return protocol;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public int getResponseSize() {
        return responseSize;
    }

    public String getReferer() {
        return referer;
    }

    public String getUserAgent() {
        return userAgent;
    }

    @Override
    public String toString() {
        return String.format(
                "LogEntry{timestamp=%s, method=%s, resource=%s, status=%d, size=%d}",
                timestamp, method, resource, statusCode, responseSize
        );
    }
}