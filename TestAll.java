package test;

import loganalyzer.CommandLineParser;import loganalyzer.LogEntry;import loganalyzer.LogParser;import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

public class TestAll {

    public static void main(String[] args) throws IOException {
        testCommandLineParserParseValidArgs();
        testCommandLineParserValidOutputExtension();
        testLogEntryParseValidLine();
        testLogEntryParseInvalidLine();
        testLogParserParseAllAndCounters();
        System.out.println("TestAll: OK");
    }

    private static void testCommandLineParserParseValidArgs() {
        CommandLineParser parser = new CommandLineParser();
        String[] args = {
                "--path", "sample.log",
                "--format", "markdown",
                "--output", "report.md",
                "--from", "2025-01-01",
                "--to", "2025-01-31"
        };

        CommandLineParser.CommandLineArgs parsed = parser.parse(args);

        assertEquals("path", "sample.log", parsed.path);
        assertEquals("format", "markdown", parsed.format);
        assertEquals("output", "report.md", parsed.output);
        assertEquals("from", LocalDate.of(2025, 1, 1), parsed.from);
        assertEquals("to", LocalDate.of(2025, 1, 31), parsed.to);
    }

    private static void testCommandLineParserValidOutputExtension() {
        assertTrue("json extension", CommandLineParser.isValidOutputExtension("json", "out.json"));
        assertTrue("markdown extension", CommandLineParser.isValidOutputExtension("markdown", "out.md"));
        assertTrue("adoc extension", CommandLineParser.isValidOutputExtension("adoc", "out.adoc"));
        assertTrue("null output is allowed", CommandLineParser.isValidOutputExtension("json", null));

        assertFalse("wrong json extension", CommandLineParser.isValidOutputExtension("json", "out.txt"));
        assertFalse("wrong markdown extension", CommandLineParser.isValidOutputExtension("markdown", "out.txt"));
    }

    private static void testLogEntryParseValidLine() {
        String line = "93.180.71.3 - - [17/May/2015:08:05:32 +0000] \"GET /downloads/product_1 HTTP/1.1\" 304 0 \"-\" \"Debian APT-HTTP/1.3\"";

        LogEntry entry = LogEntry.parse(line);

        assertNotNull("entry", entry);
        assertEquals("remoteAddr", "93.180.71.3", entry.getRemoteAddr());
        assertEquals("remoteUser", "-", entry.getRemoteUser());
        assertEquals("method", "GET", entry.getMethod());
        assertEquals("resource", "/downloads/product_1", entry.getResource());
        assertEquals("protocol", "HTTP/1.1", entry.getProtocol());
        assertEquals("statusCode", 304, entry.getStatusCode());
        assertEquals("responseSize", 0, entry.getResponseSize());
        assertEquals("referer", "-", entry.getReferer());
    }

    private static void testLogEntryParseInvalidLine() {
        String broken = "this is not nginx log line";
        LogEntry entry = LogEntry.parse(broken);
        if (entry != null) {
            throw new AssertionError("invalid line must return null");
        }
    }

    private static void testLogParserParseAllAndCounters() throws IOException {
        Path tempFile = Files.createTempFile("nginx-test", ".log");

        String valid1 = "93.180.71.3 - - [17/May/2015:08:05:32 +0000] \"GET /downloads/product_1 HTTP/1.1\" 304 0 \"-\" \"Debian APT-HTTP/1.3\"";
        String invalid = "bad line";
        String valid2 = "80.91.33.133 - - [17/May/2015:08:05:38 +0000] \"GET /downloads/product_2 HTTP/1.1\" 200 490 \"-\" \"Debian APT-HTTP/1.3\"";

        Files.writeString(tempFile, valid1 + System.lineSeparator() + invalid + System.lineSeparator() + valid2);

        try {
            LogParser parser = new LogParser(tempFile);
            List entries = parser.parseAll();

            assertEquals("entries size", 2, entries.size());
            assertEquals("processed", 3, parser.getProcessedLines());
            assertEquals("parsed", 2, parser.getParsedLines());
            assertEquals("skipped", 1, parser.getSkippedLines());
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    private static void assertEquals(String name, Object expected, Object actual) {
        if (expected == null && actual == null) {
            return;
        }
        if (expected != null && expected.equals(actual)) {
            return;
        }
        throw new AssertionError(name + " expected=" + expected + " actual=" + actual);
    }

    private static void assertTrue(String name, boolean value) {
        if (!value) {
            throw new AssertionError(name + " expected=true actual=false");
        }
    }

    private static void assertFalse(String name, boolean value) {
        if (value) {
            throw new AssertionError(name + " expected=false actual=true");
        }
    }

    private static void assertNotNull(String name, Object value) {
        if (value == null) {
            throw new AssertionError(name + " must not be null");
        }
    }
}
