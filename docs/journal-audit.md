# Check a journal offline

Use this command to reproduce a balance mismatch in a Java test fixture without starting a database, broker or web server. It reads the standalone PayStream journal format, not arbitrary bank statements or a production database export.

## Try it with a Java 21 JDK and Bash

Run from the repository root:

```bash
bash scripts/audit.sh INR examples/audit/opening.tsv examples/audit/journal.tsv examples/audit/closing.tsv
# OK: 1 transfer, 2 accounts, INR
```

To simulate a stale closing balance, pass the opening balances again as the final argument:

```bash
bash scripts/audit.sh INR examples/audit/opening.tsv examples/audit/journal.tsv examples/audit/opening.tsv
# Reconciliation failed: Journal does not reconcile with account balances
```

Exit codes from the Java command: **0** for a consistent journal, **1** for a failed reconciliation, **2** for usage, file or format errors. The shell script also requires a working compiler.

## File format

All three files are UTF-8 with tab-separated fields, one header line, no quoting or blank lines. Use the [example files](../examples/audit/) as templates. Account IDs are case-sensitive. Amounts must be signed 64-bit integers in minor currency units. For INR, 1250 means ₹12.50.

- Opening and closing files: `account`, `balance_minor`. Each account appears once with a nonnegative balance. At least one account is required.
- Journal: `transfer_id`, `account`, `delta_minor`, `currency`, `recorded_at`. Use a canonical UUID, an ISO currency code and an instant such as `2026-01-01T00:00:00Z`. A transfer is a debit followed by the matching credit. Preserve the original order. A header-only journal is valid if balances are unchanged.

The [adapter](../src/main/java/dev/portfolio/ledger/AuditCommand.java) parses the files; [JournalAudit](../src/main/java/dev/portfolio/ledger/JournalAudit.java) checks the transfer pairs, funds, currency, duplicate IDs and final balances. The journal is held in memory. This tool checks consistency against trusted opening balances, not authenticity. Use small, synthetic fixtures only. Never put account data, tokens or customer information into an issue.

Run `bash scripts/test-audit.sh` to exercise the success and failure paths.
