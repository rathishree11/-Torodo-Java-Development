package coop.dhenugiri.pricing;

import java.util.Locale;
import java.util.Optional;

public enum MilkType {
    COW, BUFFALO, MIXED;

    public static Optional<MilkType> parse(String raw) {
        if (raw == null) return Optional.empty();
        return switch (raw.trim().toUpperCase(Locale.ROOT)) {
            case "COW", "C" -> Optional.of(COW);
            case "BUFFALO", "BUF", "B" -> Optional.of(BUFFALO);
            case "MIXED", "MIX", "M" -> Optional.of(MIXED);
            default -> Optional.empty();
        };
    }
}
