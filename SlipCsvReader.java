package coop.dhenugiri.pricing;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class SlipCsvReader {
    private SlipCsvReader() {}
    public static List<RawSlip> read(Path file) throws IOException {
        List<RawSlip> slips = new ArrayList<>();
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.isBlank()) continue;
            String[] p = line.split(",", -1);
            String[] f = new String[RawSlip.FIELD_COUNT];
            for (int c = 0; c < f.length; c++) f[c] = c < p.length ? p[c] : "";
            slips.add(new RawSlip(f[0], f[1], f[2], f[3], f[4], f[5], f[6], f[7], f[8], f[9]));
        }
        return slips;
    }
}
