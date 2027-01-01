# Dhenugiri milk slip pricing rules

**Dhenugiri Milk Producers' Co-operative (fictional)** — accounts team
Approved by the board for all collection centres. Version 3, effective 1 November 2026.

Every time a farmer pours milk at a collection centre, the centre computer prints a **slip**. At the end of the day the centre exports all slips to a CSV file. This document says exactly how each slip is paid. If your program and this document disagree, this document wins.

Apply the rules **in the order written**. The first rule that rejects a slip decides its status, and you stop there.

---

## The slip file

`data/slips_<CENTRE>_<yyyy-MM-dd>.csv`, one slip per line, with a header line:

| Column | Meaning | Example |
| --- | --- | --- |
| `slip_no` | Unique number printed on the slip | `K04-0057` |
| `centre_id` | Collection centre | `K04` |
| `date` | Collection date, `yyyy-MM-dd` | `2026-11-18` |
| `shift` | `M` (morning) or `E` (evening) | `M` |
| `farmer_id` | Member ID, `F-` and four digits | `F-0412` |
| `milk_type` | Cow, buffalo or mixed (see R1) | `COW` |
| `litres` | Quantity poured | `7.3` |
| `fat` | FAT % from the milk analyser | `4.2` or `4.27` |
| `snf` | SNF % (solids-not-fat) from the analyser | `8.4` or `8.46` |
| `cob` | Clot-on-boiling test: `PASS` or `FAIL` | `PASS` |

The centre computers are old. Expect extra spaces, mixed upper and lower case, damaged lines and blank lines.

## The rate charts

`data/rate_chart_cow.csv` and `data/rate_chart_buffalo.csv` give **rupees per litre** for every FAT row and SNF column, in steps of 0.1.

| Chart | FAT rows | SNF columns |
| --- | --- | --- |
| Cow | 3.0 to 5.0 | 7.5 to 9.0 |
| Buffalo | 5.0 to 9.0 | 8.0 to 9.5 |

The charts were exported from a spreadsheet and printed on the board notice. Use the numbers as they are. Some cells were set by the board and do not follow any pattern, so **never calculate a rate with a formula**: always look it up.

---

## R1 — Read the slip

Clean each field, then check it. If **any** check fails, the status is `REJECTED_BAD_DATA`.

- Trim spaces from every field. Compare text without caring about upper or lower case.
- `milk_type`: `COW` or `C` means cow. `BUFFALO`, `BUF` or `B` means buffalo. `MIXED`, `MIX` or `M` means mixed. Anything else is bad data.
- `farmer_id`: after trimming and upper-casing it must be `F-` followed by exactly four digits.
- `shift`: `M` or `E`.
- `date`: a real calendar date written `yyyy-MM-dd`.
- `litres`, `fat`, `snf`: a plain decimal number such as `7`, `7.3` or `4.27` (digits, optionally one dot and more digits). Blank, negative, `7.5L` and similar are bad data.
- `cob`: `PASS` or `FAIL`.

A bad slip is still listed on the day sheet. It is never paid.

## R2 — Clot-on-boiling

If `cob` is `FAIL`, the milk was sour. Status `REJECTED_COB`. Not paid.

## R3 — Quantity

Round `litres` to **one decimal place, half up** (`7.25` becomes `7.3`, `0.44` becomes `0.4`). If the rounded value is less than `0.5`, the status is `REJECTED_QUANTITY`.

Do the rounding on the exact decimal text. Converting to `double` first gives wrong answers for some values.

## R4 — Analyser readings

The analyser sometimes shows two decimal places. The chart uses one. **Truncate** FAT and SNF to one decimal place (cut, never round up): `4.29` becomes `4.2`, `8.47` becomes `8.4`.

## R5 — Lower limits

Cow and mixed milk use the cow chart's limits. Buffalo milk uses the buffalo chart's limits. Check FAT first, then SNF.

- Truncated FAT below the lowest FAT row: `REJECTED_LOW_FAT`.
- Truncated SNF below the lowest SNF column: `REJECTED_LOW_SNF`.

A value exactly on the lowest row or column is paid.

## R6 — Upper limits

If truncated FAT is above the highest FAT row, use the highest row. If truncated SNF is above the highest SNF column, use the highest column. The slip is paid, but its status is `CAPPED` instead of `ACCEPTED` so the quality officer can see it.

## R7 — Chart rate and mixed milk

- Cow milk: cow chart. Buffalo milk: buffalo chart.
- Mixed milk: cow chart, minus a **deduction of 4%** of that chart rate. Round the deduction to two decimal places, half up, before you subtract it.

## R8 — Lean-season bonus and the amount

- From **1 March to 30 June** (both days included, every year) add a lean-season bonus per litre: ₹1.20 for buffalo milk, ₹0.80 for cow and mixed milk.
- Final rate per litre = chart rate − deduction + bonus.
- Amount = litres (from R3) × final rate, rounded to **two decimal places, half up**.

Example: cow milk, 6.5 litres, FAT 3.0, SNF 7.6, on 18 November. Chart rate ₹31.39. No deduction, no bonus. 6.5 × 31.39 = 204.035, which rounds half up to **₹204.04**.

---

## R9 — The day sheet

- Every non-blank line of the file appears on the day sheet, in file order, even if it is damaged. A line with fewer than 10 columns is treated as if the missing columns were blank (so it fails R1).
- Blank lines are skipped and not counted.
- The centre printer sometimes sends a slip twice. If a `slip_no` (trimmed) was already seen earlier in the same file, the later line gets status `DUPLICATE` and is not priced or paid.

## R10 — Totals

**Summary line.** Exactly one line, in this format and order:

```
centre=K04 date=2026-11-18 slips=133 paid=119 rejected=12 duplicates=2 litres=785.7 amount=30809.35
```

- `slips`: lines on the day sheet. `paid`: ACCEPTED + CAPPED. `rejected`: all `REJECTED_*`. `duplicates`: DUPLICATE. So `slips = paid + rejected + duplicates`.
- `litres`: total litres of paid slips, one decimal place. `amount`: total amount of paid slips, two decimal places.

**Farmer totals.** One row per valid farmer ID that appears on any slip that is not a duplicate, even if nothing was paid to that farmer that day. Sorted by farmer ID. Columns: `farmer_id,paid_litres,amount`.
