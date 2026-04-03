package loganalyzer;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

// класс для чтения и парсинга лог файлов
// читает файл построчно, не загружая весь файл в память
// это все по ссылке из тбанка
// https://www.baeldung.com/java-read-lines-large-file
// используем BufferedReader для чтения больших файлов
public class LogParser {
    private final Path filePath;
    private int processedLines = 0; // сколько строк обработали всего
    private int parsedLines = 0; // сколько успешно распарсили
    private int skippedLines = 0; // сколько пропустили (не соответствуют формату)

    // filePath путь к лог файлу
    public LogParser(Path filePath) {
        this.filePath = filePath;
    }

    // читает файл и обрабатывает каждую успешно распарсенную строку
    // lineProcessor фнкция которая вызвана для каждого LogEntry
    // throws IOException если ошибка чтения файла
    public void parse(Consumer<LogEntry> lineProcessor) throws IOException {
        // обнуляем счетчики перед началом обработки
        processedLines = 0;
        parsedLines = 0;
        skippedLines = 0;

        System.out.println("Начинаем обработку файла: " + filePath);
        // try-with-resources - автоматически закроет файл после окончания блока

        // BufferedReader читает файл буферами, а не целиком - это позволяет
        // обрабатывать файлы любого размера
        try (BufferedReader reader = Files.newBufferedReader(filePath)) {

            String line;
            long startTime = System.currentTimeMillis();

            // читаем файл построчно, пока не достигнем конца (readLine вернет null)
            while ((line = reader.readLine()) != null) {
                processedLines++;

                // пытаемся распарсить строку
                LogEntry entry = LogEntry.parse(line);

                if (entry != null) {
                    // успешно распарсили - передаем дальше
                    parsedLines++;
                    lineProcessor.accept(entry);
                } else {
                    // не удалось распарсить - просто считаем
                    skippedLines++;
                }
                // каждые 10000 строк выводим промежуточный прогресс
                if (processedLines % 10000 == 0) {
                    System.out.printf("Обработано строк: %d, успешно: %d, пропущено: %d%n",
                            processedLines, parsedLines, skippedLines);
                }
            }
            long endTime = System.currentTimeMillis();

            // Выводим итоговую статистику
            System.out.println("\nИТОГИ ОБРАБОТКИ ФАЙЛА");
            System.out.printf("Всего строк: %d%n", processedLines);
            System.out.printf("Успешно распарсено: %d (%.2f%%)%n",
                    parsedLines, (parsedLines * 100.0 / processedLines));
            System.out.printf("Пропущено: %d (%.2f%%)%n",
                    skippedLines, (skippedLines * 100.0 / processedLines));
            System.out.printf("Время обработки: %d мс%n", (endTime - startTime));
        }
    }

    // упрощенный метод собирает все записи в список
    // для очень больших файлов может вызвать OutOfMemoryError
    // OutOfMemoryError - это ошибка времени выполнения, указывающая на то, что
    // jvm не может выделить память для новоого объекта так как области памяти переполнены
    public List<LogEntry> parseAll() throws IOException {
        List<LogEntry> entries = new ArrayList<>();
        parse(entries::add);
        return entries;
    }

    public int getProcessedLines() {
        return processedLines;
    }

    public int getParsedLines() {
        return parsedLines;
    }

    public int getSkippedLines() {
        return skippedLines;
    }


}
