package parser.util;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class TablePrinter {
    private final List<String> headers;
    private final List<List<String>> rows = new ArrayList<>();

    public TablePrinter(String... headers) {
        this.headers = Arrays.asList(headers);
    }

    public void addRow(Object... values) {
        List<String> row = new ArrayList<>();
        for (Object value : values) row.add(value == null ? "-" : String.valueOf(value));
        rows.add(row);
    }

    public void print() {
        int[] widths = widths();
        printRow(headers, widths);
        printSeparator(widths);
        for (List<String> row : rows) printRow(row, widths);
    }

    private int[] widths() {
        int[] widths = new int[headers.size()];
        for (int i = 0; i < headers.size(); i++) widths[i] = headers.get(i).length();
        for (List<String> row : rows) {
            for (int i = 0; i < widths.length; i++) {
                String value = i < row.size() ? row.get(i) : "";
                widths[i] = Math.max(widths[i], value.length());
            }
        }
        return widths;
    }

    private void printRow(List<String> row, int[] widths) {
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < widths.length; i++) {
            String value = i < row.size() ? row.get(i) : "";
            line.append(padRight(value, widths[i]));
            if (i < widths.length - 1) line.append("  ");
        }
        System.out.println(line);
    }

    private void printSeparator(int[] widths) {
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < widths.length; i++) {
            line.append(repeat('-', widths[i]));
            if (i < widths.length - 1) line.append("  ");
        }
        System.out.println(line);
    }

    private String padRight(String value, int width) {
        StringBuilder result = new StringBuilder(value);
        while (result.length() < width) result.append(' ');
        return result.toString();
    }

    private String repeat(char value, int count) {
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < count; i++) result.append(value);
        return result.toString();
    }
}
