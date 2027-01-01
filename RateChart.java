package coop.dhenugiri.pricing;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A board-approved rate chart: rupees per litre for every FAT x SNF pair (one decimal place each).
 *
 * <p>The loader below was copied from an older tool. The accounts team says "some buffalo rates
 * come out blank and the program crashes". Find out why before you build on it.
 * Hint: run RateChartTest and read the chart files in a plain text editor.
 */
public final class RateChart {

    private final String name;
    private final Map<BigDecimal, Map<BigDecimal, BigDecimal>> rows;

    private RateChart(String name, Map<BigDecimal, Map<BigDecimal, BigDecimal>> rows) {
        this.name = name;
        this.rows = rows;
    }

    /** Reads a chart file such as data/rate_chart_cow.csv. */
    public static RateChart load(Path csvFile) throws IOException {
        List<String> lines = Files.readAllLines(csvFile, StandardCharsets.UTF_8);
        String[] header = lines.get(0).split(",");
        Map<BigDecimal, Map<BigDecimal, BigDecimal>> rows = new HashMap<>();
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.isBlank()) {
                continue;
            }
            String[] cells = line.split(",");
            BigDecimal fat = new BigDecimal(cells[0].trim()).setScale(1);
            Map<BigDecimal, BigDecimal> row = new HashMap<>();
            for (int c = 1; c < cells.length; c++) {
                BigDecimal snf = new BigDecimal(header[c].trim()).setScale(1);
                row.put(snf, new BigDecimal(cells[c].trim()));
            }
            rows.put(fat, row);
        }
        return new RateChart(csvFile.getFileName().toString(), rows);
    }

    /**
     * Rupees per litre at an exact chart position. Callers must truncate and cap readings first
     * (rules R4 and R6), so fat and snf always have one decimal place, for example 6.0 or 8.4.
     */
    public BigDecimal rateFor(BigDecimal fat, BigDecimal snf) {
        Map<BigDecimal, BigDecimal> row = rows.get(fat.setScale(1));
        return row == null ? null : row.get(snf.setScale(1));
    }

    /** Lowest FAT row in this chart. TODO */
    public BigDecimal minFat() {
        return rows.keySet().stream().min(BigDecimal::compareTo).orElseThrow();
    }

    /** Highest FAT row in this chart. TODO */
    public BigDecimal maxFat() {
        return rows.keySet().stream().max(BigDecimal::compareTo).orElseThrow();
    }

    /** Lowest SNF column in this chart. TODO */
    public BigDecimal minSnf() {
        return rows.values().iterator().next().keySet().stream().min(BigDecimal::compareTo).orElseThrow();
    }

    /** Highest SNF column in this chart. TODO */
    public BigDecimal maxSnf() {
        return rows.values().iterator().next().keySet().stream().max(BigDecimal::compareTo).orElseThrow();
    }

    @Override
    public String toString() {
        return "RateChart[" + name + ", " + rows.size() + " FAT rows]";
    }
}
