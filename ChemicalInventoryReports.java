import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Scanner;

/**
 * Chemical inventory reports backed only by plain text files.
 *
 * Compile: javac ChemicalInventoryReports.java
 * Run:     java ChemicalInventoryReports
 */
public class ChemicalInventoryReports {
    private static final Path DATA_DIR = Paths.get("data");
    private static final Path REPORT_DIR = Paths.get("reports");
    private static final Path INVENTORY_FILE = DATA_DIR.resolve("chemicals.txt");

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter DISPLAY_DATE =
            DateTimeFormatter.ofPattern("MMM dd, yyyy");
    private static final DateTimeFormatter REPORT_TIMESTAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    private static final DateTimeFormatter DISPLAY_TIMESTAMP =
            DateTimeFormatter.ofPattern("MMM dd, yyyy hh:mm a");

    private static final String SEPARATOR =
            "----------------------------------------------------------------------------------------------------------------";

    private static final class ChemicalRecord {
        final String id;
        final String name;
        final String casNumber;
        final String quantity;
        final String unit;
        final String location;
        final String hazardClass;
        final LocalDate dateReceived;

        ChemicalRecord(String id, String name, String casNumber,
                       String quantity, String unit, String location,
                       String hazardClass, LocalDate dateReceived) {
            this.id = id;
            this.name = name;
            this.casNumber = casNumber;
            this.quantity = quantity;
            this.unit = unit;
            this.location = location;
            this.hazardClass = hazardClass;
            this.dateReceived = dateReceived;
        }
    }

    private static final class DateRange {
        final LocalDate start;
        final LocalDate end;
        final String label;

        DateRange(LocalDate start, LocalDate end, String label) {
            this.start = start;
            this.end = end;
            this.label = label;
        }
    }

    public static void main(String[] args) {
        try (Scanner scanner = new Scanner(System.in)) {
            createRequiredFolders();
            createSampleFileIfMissing();

            boolean running = true;
            while (running) {
                printMenu();
                System.out.print("Choose an option: ");
                String choice = scanner.nextLine().trim();

                switch (choice) {
                    case "1":
                        runReport(scanner, "DAY");
                        break;
                    case "2":
                        runReport(scanner, "WEEK");
                        break;
                    case "3":
                        runReport(scanner, "MONTH");
                        break;
                    case "4":
                        runReport(scanner, "YEAR");
                        break;
                    case "5":
                        showInventory();
                        break;
                    case "0":
                        running = false;
                        System.out.println("Exiting Chemical Inventory Reports.");
                        break;
                    default:
                        System.out.println("Invalid option. Please choose 0 to 5.");
                }
            }
        } catch (IOException ex) {
            System.err.println("File operation failed: " + ex.getMessage());
        }
    }

    private static void printMenu() {
        System.out.println();
        System.out.println("==============================================================");
        System.out.println("       LABORATORY CHEMICAL INVENTORY - REPORTS");
        System.out.println("==============================================================");
        System.out.println("1. Filter by day");
        System.out.println("2. Filter by week");
        System.out.println("3. Filter by month");
        System.out.println("4. Filter by year");
        System.out.println("5. View all inventory records");
        System.out.println("0. Exit");
        System.out.println("--------------------------------------------------------------");
    }

    private static void createRequiredFolders() throws IOException {
        Files.createDirectories(DATA_DIR);
        Files.createDirectories(REPORT_DIR);
    }

    /**
     * Creates sample data only when the text file does not yet exist.
     * Existing inventory files are never overwritten.
     */
    private static void createSampleFileIfMissing() throws IOException {
        if (Files.exists(INVENTORY_FILE)) {
            return;
        }

        List<String> sample = new ArrayList<String>();
        sample.add("# ID|Chemical Name|CAS Number|Quantity|Unit|Storage Location|Hazard Class|Date Received");
        sample.add("CH-001|Ethanol|64-17-5|5|L|Cabinet A-01|Flammable|2026-11-28");
        sample.add("CH-002|Sodium Chloride|7647-14-5|2|kg|Cabinet B-02|Irritant|2026-11-25");
        sample.add("CH-003|Acetone|67-64-1|3|L|Cabinet A-03|Flammable|2026-11-20");
        sample.add("CH-004|Hydrochloric Acid|7647-01-0|1|L|Acid Cabinet C-01|Corrosive|2026-10-15");
        sample.add("CH-005|Distilled Water|7732-18-5|10|L|Storage Shelf D-01|Not classified|2026-09-03");

        Files.write(INVENTORY_FILE, sample, StandardCharsets.UTF_8);
        System.out.println("Created sample inventory file: " + INVENTORY_FILE);
    }

    private static List<ChemicalRecord> loadInventory() throws IOException {
        List<ChemicalRecord> records = new ArrayList<ChemicalRecord>();

        try (BufferedReader reader = Files.newBufferedReader(
                INVENTORY_FILE, StandardCharsets.UTF_8)) {
            String line;
            int lineNumber = 0;

            while ((line = reader.readLine()) != null) {
                lineNumber++;
                String trimmed = line.trim();

                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }

                // Split into exactly 8 fields; preserve empty fields for validation.
                String[] fields = line.split("\\|", -1);
                if (fields.length != 8) {
                    System.err.println("Skipping malformed inventory line "
                            + lineNumber + ": expected 8 fields.");
                    continue;
                }

                try {
                    String id = required(fields[0], "ID");
                    String name = required(fields[1], "Chemical Name");
                    String cas = required(fields[2], "CAS Number");
                    String quantity = required(fields[3], "Quantity");
                    String unit = required(fields[4], "Unit");
                    String location = required(fields[5], "Storage Location");
                    String hazard = required(fields[6], "Hazard Class");
                    LocalDate received = LocalDate.parse(fields[7].trim(), DATE_FORMAT);

                    records.add(new ChemicalRecord(id, name, cas, quantity,
                            unit, location, hazard, received));
                } catch (IllegalArgumentException ex) {
                    System.err.println("Skipping invalid inventory line "
                            + lineNumber + ": " + ex.getMessage());
                }
            }
        }

        records.sort(Comparator.comparing((ChemicalRecord r) -> r.dateReceived)
                .thenComparing(r -> r.id));
        return records;
    }

    private static String required(String value, String fieldName) {
        String cleaned = value.trim();
        if (cleaned.isEmpty()) {
            throw new IllegalArgumentException(fieldName + " cannot be empty.");
        }
        return cleaned;
    }

    private static void runReport(Scanner scanner, String periodType) throws IOException {
        LocalDate selectedDate = askForDate(scanner);
        if (selectedDate == null) {
            return;
        }

        DateRange range = buildDateRange(periodType, selectedDate);
        List<ChemicalRecord> allRecords = loadInventory();
        List<ChemicalRecord> matchingRecords = new ArrayList<ChemicalRecord>();

        for (ChemicalRecord record : allRecords) {
            if (!record.dateReceived.isBefore(range.start)
                    && !record.dateReceived.isAfter(range.end)) {
                matchingRecords.add(record);
            }
        }

        String report = buildReport(range, matchingRecords);
        System.out.println();
        System.out.println(report);

        Path outputFile = REPORT_DIR.resolve(
                "chemical_report_" + periodType.toLowerCase() + "_"
                        + LocalDateTime.now().format(REPORT_TIMESTAMP) + ".txt");
        Files.write(outputFile, report.getBytes(StandardCharsets.UTF_8));

        System.out.println();
        System.out.println("Report saved to: " + outputFile.toString());
        offerPrintConfirmation(scanner);
    }

    private static LocalDate askForDate(Scanner scanner) {
        while (true) {
            System.out.print("Enter date (yyyy-MM-dd), or press Enter for today: ");
            String input = scanner.nextLine().trim();

            if (input.isEmpty()) {
                return LocalDate.now();
            }

            try {
                return LocalDate.parse(input, DATE_FORMAT);
            } catch (DateTimeParseException ex) {
                System.out.println("Invalid date. Example format: 2026-11-28");
            }
        }
    }

    private static DateRange buildDateRange(String periodType, LocalDate date) {
        switch (periodType) {
            case "DAY":
                return new DateRange(date, date,
                        "Day: " + date.format(DISPLAY_DATE));

            case "WEEK":
                LocalDate monday = date.with(
                        TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                LocalDate sunday = monday.plusDays(6);
                return new DateRange(monday, sunday,
                        "Week: " + monday.format(DISPLAY_DATE)
                                + " to " + sunday.format(DISPLAY_DATE));

            case "MONTH":
                LocalDate firstDay = date.with(TemporalAdjusters.firstDayOfMonth());
                LocalDate lastDay = date.with(TemporalAdjusters.lastDayOfMonth());
                return new DateRange(firstDay, lastDay,
                        "Month: " + date.format(DateTimeFormatter.ofPattern("MMMM yyyy")));

            case "YEAR":
                LocalDate firstDate = LocalDate.of(date.getYear(), 1, 1);
                LocalDate lastDate = LocalDate.of(date.getYear(), 12, 31);
                return new DateRange(firstDate, lastDate,
                        "Year: " + date.getYear());

            default:
                throw new IllegalArgumentException("Unsupported period: " + periodType);
        }
    }

    private static String buildReport(DateRange range,
                                      List<ChemicalRecord> records) {
        StringBuilder report = new StringBuilder();
        report.append("LABORATORY CHEMICAL INVENTORY & MANAGEMENT SYSTEM\n");
        report.append("CHEMICAL INVENTORY FILTERED REPORT\n");
        report.append(SEPARATOR).append("\n");
        report.append(range.label).append("\n");
        report.append("Date range: ")
                .append(range.start.format(DISPLAY_DATE))
                .append(" - ")
                .append(range.end.format(DISPLAY_DATE)).append("\n");
        report.append("Generated: ")
                .append(LocalDateTime.now().format(DISPLAY_TIMESTAMP)).append("\n");
        report.append(SEPARATOR).append("\n");

        if (records.isEmpty()) {
            report.append("No chemical inventory records found for this period.\n");
        } else {
            report.append(String.format("%-9s | %-22s | %-13s | %-10s | %-18s | %-14s | %s%n",
                    "ID", "CHEMICAL", "CAS NUMBER", "QUANTITY",
                    "LOCATION", "HAZARD", "DATE RECEIVED"));
            report.append(SEPARATOR).append("\n");

            for (ChemicalRecord record : records) {
                String chemicalName = shorten(record.name, 22);
                String location = shorten(record.location, 18);
                String quantity = record.quantity + " " + record.unit;

                report.append(String.format("%-9s | %-22s | %-13s | %-10s | %-18s | %-14s | %s%n",
                        shorten(record.id, 9),
                        chemicalName,
                        shorten(record.casNumber, 13),
                        shorten(quantity, 10),
                        location,
                        shorten(record.hazardClass, 14),
                        record.dateReceived.format(DATE_FORMAT)));
            }
        }

        report.append(SEPARATOR).append("\n");
        report.append("TOTAL MATCHING RECORDS: ").append(records.size()).append("\n");
        report.append(SEPARATOR).append("\n");
        report.append("Note: This report lists inventory records by Date Received.\n");
        report.append("Verify the current stock and chemical safety information before use.\n");
        return report.toString();
    }

    private static String shorten(String value, int maxLength) {
        if (value.length() <= maxLength) {
            return value;
        }
        if (maxLength <= 3) {
            return value.substring(0, maxLength);
        }
        return value.substring(0, maxLength - 3) + "...";
    }

    private static void showInventory() throws IOException {
        List<ChemicalRecord> records = loadInventory();
        DateRange allDates = new DateRange(
                records.isEmpty() ? LocalDate.now() : records.get(0).dateReceived,
                records.isEmpty() ? LocalDate.now()
                        : records.get(records.size() - 1).dateReceived,
                "All inventory records");

        System.out.println();
        System.out.println(buildReport(allDates, records));
    }

    /**
     * Console printing sends the report to the terminal. This prompt provides
     * a convenient reminder that the saved TXT file can also be printed.
     */
    private static void offerPrintConfirmation(Scanner scanner) {
        System.out.println("To print this report, use your terminal's Print command,");
        System.out.println("or open the saved TXT file and choose File > Print.");
        System.out.print("Press Enter to return to the menu...");
        scanner.nextLine();
    }
}
