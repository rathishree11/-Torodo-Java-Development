package coop.dhenugiri.pricing;

import java.util.Locale;
import java.util.Optional;

/** Morning (M) or evening (E) collection. This class is complete. */
public enum Shift {
    MORNING("M"),
    EVENING("E");

    private final String code;

    Shift(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    public static Optional<Shift> parse(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        return switch (raw.trim().toUpperCase(Locale.ROOT)) {
            case "M" -> Optional.of(MORNING);
            case "E" -> Optional.of(EVENING);
            default -> Optional.empty();
        };
    }
}
