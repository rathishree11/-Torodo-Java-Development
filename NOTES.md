# Implementation notes

- **Chart lookup bug:** chart CSV values such as `3` and `3.0` were stored as `BigDecimal` keys with different scales. `BigDecimal.equals` treats those as different keys. I normalized FAT and SNF keys to one decimal place when loading and looking up the chart, and added min/max limit methods.
- **CSV reader crash:** damaged rows can contain fewer than ten columns, and Java's default `split` drops trailing empty columns. I used `split(",", -1)`, padded missing columns with empty strings, and skipped blank lines.
- **Milk type crash:** the original parser called `valueOf` directly, which throws for aliases and different casing. I now trim, uppercase, map all rulebook aliases, and return an empty Optional for unknown values.
- **BigDecimal lesson:** decimal quantities and money should be constructed from text and rounded with an explicit scale and rounding mode. This avoids binary floating-point representation errors and makes the payment rules reproducible.
