package loganalyzer;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

// Парсер аргументов командной строки
// Преобразует массив строк из main в объект CommandLineArgs

public class CommandLineParser {

    // класс для хранения распарсенных аргументов
    public static class CommandLineArgs {
        public String path; // путь к лог файлу
        public String format; // формат вывода json/markdown/adoc
        public String output; // путь для сохранения результата
        public LocalDate from; // начальная дата
        public LocalDate to; // конечная дата

        @Override
        public String toString() {
            return String.format(
                    "CommandLineArgs{path='%s', format='%s', output='%s', from=%s, to=%s}",
                    path, format, output, from, to
            );
        }
    }

    // проходим по массиву аргуметов и заполняем CommandLineArgs
    // args - массив аргументов из командной строки то, что приходит в main
    // возвращаем заполненный объект с параметрами
    // при ошибках System.exit(2) - программа завершается с кодом ошибки
    // System.exit - это метод который принудительно завершает работу
    // исключения обрабатывают ошибки, которые позволяет программе продолжить работу,
    // а System.exit это финальная команда выхода
    public CommandLineArgs parse(String[] args) {
        CommandLineArgs result = new CommandLineArgs();

        // проходим по всем аргументам
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--path":
                case "-p":
                    // проверяем что не конец массива
                    if (i + 1 < args.length) {
                        // ++i увеличивает индекс и возвращает новое значение
                        // мы типо перепрыгиваем через значение которое изначально прочитали
                        result.path = args[++i];
                    } else {
                        System.err.println("Ошибка: --path нужно указать путь к файлу");
                        System.exit(2);
                        // 2 - это некорректное использование программы
                    }
                    break;

                case "--format":
                case "-f":
                    if (i + 1 < args.length) {
                        result.format = args[++i];
                    } else {
                        System.err.println("Ошибка: --format нужно указать формат (json/markdown/adoc)");
                        System.exit(2);
                    }
                    break;

                case "--output":
                case "-o":
                    if (i + 1 < args.length) {
                        result.output = args[++i];
                    } else {
                        System.err.println("Ошибка: --output нужно указать путь для сохранения");
                        System.exit(2);
                    }
                    break;

                case "--from":
                    if (i + 1 < args.length) {
                        try {
                            // пытаемся распарсить строку как дату
                            // LocalDate.parse() выбросит исключение, если формат неверный
                            result.from = LocalDate.parse(args[++i]);
                        } catch (DateTimeParseException e) {
                            System.err.println("Ошибка: Неверный формат даты для --from");
                            System.exit(2);
                        }
                    } else {
                        System.err.println("Ошибка: --from нужно указать дату");
                        System.exit(2);
                    }
                    break;

                case "--to":
                    if (i + 1 < args.length) {
                        try {
                            result.to = LocalDate.parse(args[++i]);
                        } catch (DateTimeParseException e) {
                            System.err.println("Ошибка: Неверный формат даты для --to");
                            System.exit(2);
                        }
                    } else {
                        System.err.println("Ошибка: --to нужно указать дату");
                        System.exit(2);
                    }
                    break;

                default:
                    // если аргумент начинается с -- но не совпал ни с одним case
                    System.err.println("Ошибка: Неизвестный аргумент: " + args[i]);
                    System.exit(2);
            }
        }

        // проверка обязательных параметров
        if (result.path == null) {
            System.err.println("Ошибка: Обязательный параметр --path не указан");
            System.exit(2);
        }

        if (result.format == null) {
            System.err.println("Ошибка: Обязательный параметр --format не указан");
            System.exit(2);
        }

        // проверка поддерживаемых форматов
        if (!result.format.equals("json") && !result.format.equals("markdown") && !result.format.equals("adoc")) {
            System.err.println("Ошибка: Неподдерживаемый формат. Поддерживаются: json, markdown, adoc");
            System.exit(2);
        }

        // проверка дат
        if (result.from != null && result.to != null) {
            if (result.from.isAfter(result.to) || result.from.equals(result.to)) {
                System.err.println("Ошибка: Дата --from должна быть раньше --to");
                System.exit(2);
            }
        }
        return result;
    }

    // метод для проверки расширения файла
    // используется в main.java перед записью результата
    // format - формат отчета (json/markdown/adoc)
    // outputPath - путь к файлу для сохранения
    // return true - если расширение соотвествует формату
    public static boolean isValidOutputExtension(String format, String outputPath) {
        if (outputPath == null) return true;

        switch (format) {
            case "json":
                return outputPath.endsWith(".json");
            case "markdown":
                return outputPath.endsWith(".md");
            case "adoc":
                return outputPath.endsWith(".adoc");
            default:
                return false;
        }
    }
}