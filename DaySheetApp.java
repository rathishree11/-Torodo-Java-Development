package coop.dhenugiri.pricing;

import java.io.IOException;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Command-line tool: prices one centre's day file and writes three output files.
 *
 * <pre>
 *   mvn -q compile exec:java -Dexec.args="data/slips_K04_2026-11-18.csv data output"
 * </pre>
 *
 * Arguments: the slips file, the folder that holds both rate charts, the output folder.
 * This class is complete; it only works once the TODOs in the other classes are done.
 */
public final class DaySheetApp {

    private static final Pattern FILE_NAME = Pattern.compile("slips_([A-Z0-9]+)_(\\d{4}-\\d{2}-\\d{2})\\.csv");

    private DaySheetApp() {
    }

    public static void main(String[] args) throws IOException {
        if (args.length != 3) {
            System.err.println("usage: DaySheetApp <slips.csv> <charts folder> <output folder>");
            System.exit(2);
        }
        Path slipsFile = Path.of(args[0]);
        Path chartsDir = Path.of(args[1]);
        Path outDir = Path.of(args[2]);

        Matcher m = FILE_NAME.matcher(slipsFile.getFileName().toString());
        if (!m.matches()) {
            System.err.println("slips file must be named slips_<CENTRE>_<yyyy-MM-dd>.csv");
            System.exit(2);
        }
        String centre = m.group(1);
        String date = m.group(2);

        SlipPricer pricer = new SlipPricer(
                RateChart.load(chartsDir.resolve("rate_chart_cow.csv")),
                RateChart.load(chartsDir.resolve("rate_chart_buffalo.csv")));
        List<RawSlip> slips = SlipCsvReader.read(slipsFile);
        DaySheet sheet = DaySheet.build(centre, date, slips, pricer);

        Files.createDirectories(outDir);
        String suffix = centre + "_" + date;
        writeDaySheet(sheet, outDir.resolve("daysheet_" + suffix + ".csv"));
        writeFarmerTotals(sheet, outDir.resolve("farmer_totals_" + suffix + ".csv"));
        Files.writeString(outDir.resolve("summary_" + suffix + ".txt"), sheet.summaryLine() + System.lineSeparator(),
                StandardCharsets.UTF_8);
        System.out.println(sheet.summaryLine());
    }

    private static void writeDaySheet(DaySheet sheet, Path file) throws IOException {
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(file, StandardCharsets.UTF_8))) {
            out.println("slip_no,farmer_id,shift,milk_type,litres,fat_used,snf_used,status,rate,amount");
            for (PricedSlip p : sheet.lines()) {
                RawSlip r = p.raw();
                out.println(String.join(",",
                        r.slipNo().trim(),
                        p.farmerId() == null ? r.farmerId().trim() : p.farmerId(),
                        r.shift().trim(),
                        p.milkType() == null ? r.milkType().trim() : p.milkType().name(),
                        text(p.litres()),
                        text(p.fatUsed()),
                        text(p.snfUsed()),
                        p.status().name(),
                        text(p.rate()),
                        text(p.amount())));
            }
        }
    }

    private static void writeFarmerTotals(DaySheet sheet, Path file) throws IOException {
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(file, StandardCharsets.UTF_8))) {
            out.println("farmer_id,paid_litres,amount");
            for (DaySheet.FarmerTotal t : sheet.farmerTotals().values()) {
                out.println(t.farmerId() + "," + text(t.paidLitres()) + "," + text(t.amount()));
            }
        }
    }

    private static String text(BigDecimal value) {
        return value == null ? "" : value.toPlainString();
    }
}
