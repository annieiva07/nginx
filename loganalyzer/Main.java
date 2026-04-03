package loganalyzer;

import loganalyzer.CommandLineParser;
import loganalyzer.CommandLineParser.CommandLineArgs;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;

// в этом классе делаем все что делали в остальных
// парсим аргументы из командной строки
// проверяет файлы и права доступа
// читаем лог файлы построчно
// собираем статистику
// сохраняем результатт в нужном формате
// 0 - успех
// 1 - непредвиденная ошибка
// 2 - ошибка использования
public class Main {
    public static void main(String[] args) {
        try {
            // парсим аргументы командной строки
            CommandLineParser parser = new CommandLineParser();
            CommandLineArgs arguments = parser.parse(args);

            System.out.println("Анализатор логов запущен");
            System.out.println("Параметры: " + arguments);

            // проверяем входной файл
            // проверяем, что путь не содержит шаблонов
            if (arguments.path.contains("*") || arguments.path.contains("?")) {
                System.err.println("Ошибка: Шаблоны * ? не поддерживаются");
                System.exit(2);
            }

            Path inputPath = Paths.get(arguments.path);
            if (!Files.exists(inputPath)) {
                System.err.println("Ошибка: Файл не найден: " + arguments.path);
                System.exit(2);
            }

            if (!Files.isRegularFile(inputPath)) {
                System.err.println("Ошибка: Указанный путь не является файлом: " + arguments.path);
                System.exit(2);
            }

            String fileName = inputPath.toString();
            if (!fileName.endsWith(".log") && !fileName.endsWith(".txt")) {
                System.err.println("Ошибка: Неподдерживаемый формат файла. Поддерживаются: .log, .txt");
                System.exit(2);
            }

            // проверяем выходной файл
            if (arguments.output != null) {
                Path outputPath = Paths.get(arguments.output);

                // проверяем, существует ли уже файл
                if (Files.exists(outputPath)) {
                    System.err.println("Ошибка: Выходной файл уже существует: " + arguments.output);
                    System.exit(2);
                }

                // проверяем, можно ли писать в директорию
                Path parentDir = outputPath.getParent();
                if (parentDir != null && !Files.isWritable(parentDir)) {
                    System.err.println("Ошибка: Нет прав на запись в директорию: " + parentDir);
                    System.exit(2);
                }

                // проверяем расширение файла
                if (!CommandLineParser.isValidOutputExtension(arguments.format, arguments.output)) {
                    System.err.println("Ошибка: Расширение файла не соответствует формату " + arguments.format);
                    System.exit(2);
                }
            }

            // обрабатываем файл и собираем статистику
            System.out.println("\nНачинаем обработку файла: " + inputPath.toAbsolutePath());

            // создаем сборщик статистики с фильтрами по датам
            StatisticsCollector collector = new StatisticsCollector(arguments.from, arguments.to);

            // создаем парсер логов
            LogParser logParser = new LogParser(inputPath);

            // обрабатываем файл - для каждой записи вызываем collector.process()
            logParser.parse(entry -> collector.process(entry));

            // получаем готовую статистику
            StatisticsCollector.Statistics stats = collector.getStatistics();

            System.out.println();
            System.out.println("Обработка завершена. Собрана статистика по " + stats.totalRequests + " запросам.");

            // форматируем результат
            Formatter formatter;
            String[] files = { arguments.path };

            if (arguments.format.equals("json")) {
                formatter = new JsonFormatter(files);
            } else if (arguments.format.equals("markdown")) {
                formatter = new MarkdownFormatter(files, arguments.from, arguments.to);
            } else {
                System.err.println("Ошибка: Неподдерживаемый формат: " + arguments.format);
                System.exit(2);
                return;
            }

            String result = formatter.format(stats);

            // сохраняем результат
            if (arguments.output != null) {
                Path outputPath = Paths.get(arguments.output);
                Files.writeString(outputPath, result);
                System.out.println();
                System.out.println("Результат сохранен в файл: " + outputPath.toAbsolutePath());
            } else {
                // если output не указан - выводим в консоль
                System.out.println("\n" + result);
            }

            System.out.println();
            System.out.println("Программа успешно завершена");
            System.exit(0);

        } catch (IOException e) {
            System.err.println("Ошибка ввода-вывода: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        } catch (Exception e) {
            System.err.println("Непредвиденная ошибка: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
}