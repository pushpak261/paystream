package dev.portfolio.ledger;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Currency;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Offline adapter for the standalone ledger. Never connects to a database. */
public final class AuditCommand {
    private AuditCommand() {}

    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }

    static int run(String[] args, PrintStream out, PrintStream err) {
        if (args.length != 4) {
            err.println("Usage: AuditCommand CURRENCY opening.tsv journal.tsv closing.tsv");
            return 2;
        }
        try {
            Currency currency = Currency.getInstance(args[0]);
            if (currency.getDefaultFractionDigits() < 0) {
                throw new IllegalArgumentException("No currency minor units");
            }
            var opening = balances(Path.of(args[1]));
            var entries = journal(Path.of(args[2]));
            var closing = balances(Path.of(args[3]));
            JournalAudit.verify(opening, currency, new Ledger.Snapshot(closing, entries));
            int count = entries.size() / 2;
            out.printf("OK: %d transfer%s, %d accounts, %s%n",
                    count, count == 1 ? "" : "s", opening.size(), currency);
            return 0;
        } catch (IOException | IllegalArgumentException e) {
            err.println("Input error: " + e.getMessage());
            return 2;
        } catch (IllegalStateException | ArithmeticException e) {
            err.println("Reconciliation failed: " + e.getMessage());
            return 1;
        }
    }

    private static Map<String, Long> balances(Path file) throws IOException {
        Map<String, Long> values = new LinkedHashMap<>();
        read(file, "account\tbalance_minor", 2, fields -> {
            long value = Long.parseLong(fields[1]);
            if (value < 0 || values.putIfAbsent(fields[0], value) != null) {
                throw new IllegalArgumentException("Negative balance or duplicate account");
            }
        });
        if (values.isEmpty()) throw new IllegalArgumentException(file + ": no accounts");
        return values;
    }

    private static List<Ledger.Entry> journal(Path file) throws IOException {
        var entries = new ArrayList<Ledger.Entry>();
        read(file, "transfer_id\taccount\tdelta_minor\tcurrency\trecorded_at", 5, fields -> {
            UUID id = UUID.fromString(fields[0]);
            if (!id.toString().equalsIgnoreCase(fields[0])) {
                throw new IllegalArgumentException("Expected canonical UUID");
            }
            entries.add(new Ledger.Entry(id, fields[1], Long.parseLong(fields[2]),
                    Currency.getInstance(fields[3]), Instant.parse(fields[4])));
        });
        return entries;
    }

    private static void read(Path file, String header, int width,
                             java.util.function.Consumer<String[]> accept) throws IOException {
        try (var reader = Files.newBufferedReader(file)) {
            if (!header.equals(reader.readLine())) {
                throw new IllegalArgumentException(file + ":1: expected header " + header);
            }
            int line = 1;
            String row;
            while ((row = reader.readLine()) != null) {
                line++;
                String[] fields = row.split("\t", -1);
                if (fields.length != width || java.util.Arrays.stream(fields)
                        .anyMatch(f -> f.isBlank() || !f.equals(f.strip()))) {
                    throw new IllegalArgumentException(file + ":" + line + ": invalid fields");
                }
                try {
                    accept.accept(fields);
                } catch (IllegalArgumentException | DateTimeParseException e) {
                    throw new IllegalArgumentException(file + ":" + line + ": invalid record");
                }
            }
        }
    }
}
