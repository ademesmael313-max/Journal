# MT5 closed-position CSV import

This is a **limited, manual import**, not an MT5 broker connection or native HTML/XLSX report reader. Copy closed **position** rows from an MT5 account history report into a UTF-8 comma-separated CSV with exactly these unique header names (additional columns are ignored):

```csv
position,symbol,type,volume,open_time,open_price,close_time,close_price,commission,swap,profit
12345,EURUSD,buy,0.1,2026.12.01 12:00:00,1.05,2026.12.01 14:00:00,1.06,-0.70,-0.10,100.00
```

Each row must represent one fully closed position, not individual deals or orders. `position` is the MT5 position ticket. `type` is `buy` or `sell`; volume is in lots. Use a dot for decimal numbers without thousands separators. Times must be in `yyyy.MM.dd HH:mm:ss` format. In Settings enter the **broker's report time zone**, as an IANA zone such as `Europe/Helsinki` or `UTC`. Ask your broker if you are unsure; the device's time zone may differ. Ambiguous and nonexistent DST times are rejected.

`profit` is gross position profit; `commission` and `swap` are signed amounts, all in the journal's selected account currency. Net P&L is their sum. Do not use a report where profit already includes these charges or has additional charges not represented here. No currency conversion is performed. Cross-check results with MT5. The app will not infer instrument type, contract size, partial fills, or missing values; imported symbols start as Forex and can be reclassified. Broker-reported trades do not calculate R-multiple because lot-based cash risk is not available.

Use the same account identifier for every import from that account. Existing position IDs are skipped, never updated. A different identifier creates duplicates; position tickets from different accounts require distinct identifiers. Preview and confirm before saving. Invalid rows reject the entire file; unsupported files, multiline fields, deal reports, and native HTML or Excel reports must be converted and checked manually first. Imported trades are not automatically synchronized with MT5. Back up your journal before importing.
