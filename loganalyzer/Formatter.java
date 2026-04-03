package loganalyzer;

import loganalyzer.StatisticsCollector.Statistics;

// интерфейс для всех форматтеров вывода
// каждый формат должен уметь превращать Statistics в строку
public interface Formatter {
    String format(Statistics stats);
}
