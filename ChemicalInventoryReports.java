import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SpinnerDateModel;
import javax.swing.table.DefaultTableModel;

/**
 * Laboratory Chemical Inventory Reports.
 * Uses Swing for the user interface and a TXT file for inventory storage.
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

    private JFrame frame;
    private JTable inventoryTable;
    private DefaultTableModel tableModel;
    private JSpinner dateSpinner;
    private JLabel periodLabel;
    private JLabel countLabel;
    private List<ChemicalRecord> displayedRecords = new ArrayList<ChemicalRecord>();
    private DateRange displayedRange;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                createRequiredFolders();
                createSampleFileIfMissing();
                new ChemicalInventoryReports().createAndShowGUI();
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(null,
                        "Could not open inventory files:\n" + ex.getMessage(),
                        "File Error", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private static void createRequiredFolders() throws IOException {
        Files.createDirectories(DATA_DIR);
        Files.createDirectories(REPORT_DIR);
    }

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
    }

    private void createAndShowGUI() {
        frame = new JFrame("Laboratory Chemical Inventory - Reports");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1120, 650);
        frame.setLocationRelativeTo(null);
        frame.setLayout(new BorderLayout(12, 12));

        JLabel heading = new JLabel("CHEMICAL INVENTORY REPORTS", SwingConstants.CENTER);
        heading.setFont(new Font("Arial", Font.BOLD, 23));
        heading.setBorder(BorderFactory.createEmptyBorder(18, 10, 8, 10));
        frame.add(heading, BorderLayout.NORTH);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 12));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(0, 16, 12, 16));

        JPanel filterPanel = new JPanel(new GridBagLayout());
        filterPanel.setBorder(BorderFactory.createTitledBorder("Filter Inventory Records"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(7, 7, 7, 7);
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0;
        gbc.gridy = 0;
        filterPanel.add(new JLabel("Reference date:"), gbc);

        dateSpinner = new JSpinner(new SpinnerDateModel(new Date(), null, null,
                java.util.Calendar.DAY_OF_MONTH));
        dateSpinner.setEditor(new JSpinner.DateEditor(dateSpinner, "MMMM dd, yyyy"));
        dateSpinner.setPreferredSize(new java.awt.Dimension(175, 30));
        gbc.gridx = 1;
        filterPanel.add(dateSpinner, gbc);

        JButton todayButton = new JButton("Today");
        todayButton.addActionListener(this::showToday);
        gbc.gridx = 2;
        filterPanel.add(todayButton, gbc);

        JButton dayButton = new JButton("Daily");
        dayButton.addActionListener(e -> filterRecords("DAY"));
        gbc.gridx = 3;
        filterPanel.add(dayButton, gbc);

        JButton weekButton = new JButton("Weekly");
        weekButton.addActionListener(e -> filterRecords("WEEK"));
        gbc.gridx = 4;
        filterPanel.add(weekButton, gbc);

        JButton monthButton = new JButton("Monthly");
        monthButton.addActionListener(e -> filterRecords("MONTH"));
        gbc.gridx = 5;
        filterPanel.add(monthButton, gbc);

        JButton yearButton = new JButton("Yearly");
        yearButton.addActionListener(e -> filterRecords("YEAR"));
        gbc.gridx = 6;
        filterPanel.add(yearButton, gbc);

        JButton allButton = new JButton("Show All");
        allButton.addActionListener(e -> showAllRecords());
        gbc.gridx = 7;
        filterPanel.add(allButton, gbc);

        mainPanel.add(filterPanel, BorderLayout.NORTH);

        String[] columns = {
            "Chemical ID", "Chemical Name", "CAS Number", "Quantity",
            "Unit", "Storage Location", "Hazard Class", "Date Received"
        };
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        inventoryTable = new JTable(tableModel);
        inventoryTable.setRowHeight(25);
        inventoryTable.setAutoCreateRowSorter(true);
        mainPanel.add(new JScrollPane(inventoryTable), BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new BorderLayout());
        periodLabel = new JLabel("Showing all inventory records");
        periodLabel.setFont(new Font("Arial", Font.BOLD, 13));
        countLabel = new JLabel("Total records: 0");
        JPanel statusPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 5));
        statusPanel.add(periodLabel);
        statusPanel.add(countLabel);
        bottomPanel.add(statusPanel, BorderLayout.WEST);

        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton saveButton = new JButton("Save TXT Report");
        saveButton.addActionListener(e -> saveReport());
        JButton printButton = new JButton("Print Report");
        printButton.addActionListener(e -> printReport());
        actionPanel.add(saveButton);
        actionPanel.add(printButton);
        bottomPanel.add(actionPanel, BorderLayout.EAST);

        mainPanel.add(bottomPanel, BorderLayout.SOUTH);
        frame.add(mainPanel, BorderLayout.CENTER);

        showAllRecords();
        frame.setVisible(true);
    }

    private void showToday(ActionEvent event) {
        dateSpinner.setValue(new Date());
        filterRecords("DAY");
    }

    private LocalDate getSelectedDate() {
        Date selected = (Date) dateSpinner.getValue();
        return selected.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private void filterRecords(String periodType) {
        try {
            LocalDate selectedDate = getSelectedDate();
            displayedRange = buildDateRange(periodType, selectedDate);
            List<ChemicalRecord> allRecords = loadInventory();
            displayedRecords = new ArrayList<ChemicalRecord>();

            for (ChemicalRecord record : allRecords) {
                if (!record.dateReceived.isBefore(displayedRange.start)
                        && !record.dateReceived.isAfter(displayedRange.end)) {
                    displayedRecords.add(record);
                }
            }

            updateTable(displayedRecords);
            periodLabel.setText(displayedRange.label + " (" 
                    + displayedRange.start.format(DISPLAY_DATE) + " - "
                    + displayedRange.end.format(DISPLAY_DATE) + ")");
        } catch (IOException ex) {
            showFileError(ex);
        }
    }

    private void showAllRecords() {
        try {
            displayedRecords = loadInventory();
            LocalDate start = displayedRecords.isEmpty()
                    ? LocalDate.now() : displayedRecords.get(0).dateReceived;
            LocalDate end = displayedRecords.isEmpty()
                    ? LocalDate.now()
                    : displayedRecords.get(displayedRecords.size() - 1).dateReceived;
            displayedRange = new DateRange(start, end, "All inventory records");
            updateTable(displayedRecords);
            periodLabel.setText("Showing all inventory records");
        } catch (IOException ex) {
            showFileError(ex);
        }
    }

    private void updateTable(List<ChemicalRecord> records) {
        tableModel.setRowCount(0);
        for (ChemicalRecord record : records) {
            tableModel.addRow(new Object[] {
                record.id, record.name, record.casNumber, record.quantity,
                record.unit, record.location, record.hazardClass,
                record.dateReceived.format(DATE_FORMAT)
            });
        }
        countLabel.setText("Total records: " + records.size());
    }

    private static List<ChemicalRecord> loadInventory() throws IOException {
        List<ChemicalRecord> records = new ArrayList<ChemicalRecord>();
        if (!Files.exists(INVENTORY_FILE)) {
            createSampleFileIfMissing();
        }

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

                String[] fields = line.split("\\|", -1);
                if (fields.length != 8) {
                    System.err.println("Skipping malformed inventory line " + lineNumber);
                    continue;
                }

                try {
                    records.add(new ChemicalRecord(
                            required(fields[0], "ID"),
                            required(fields[1], "Chemical Name"),
                            required(fields[2], "CAS Number"),
                            required(fields[3], "Quantity"),
                            required(fields[4], "Unit"),
                            required(fields[5], "Storage Location"),
                            required(fields[6], "Hazard Class"),
                            LocalDate.parse(fields[7].trim(), DATE_FORMAT)
                    ));
                } catch (RuntimeException ex) {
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

    private static DateRange buildDateRange(String periodType, LocalDate date) {
        switch (periodType) {
            case "DAY":
                return new DateRange(date, date, "Daily Report");
            case "WEEK":
                LocalDate monday = date.with(
                        TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                LocalDate sunday = monday.plusDays(6);
                return new DateRange(monday, sunday, "Weekly Report");
            case "MONTH":
                return new DateRange(
                        date.with(TemporalAdjusters.firstDayOfMonth()),
                        date.with(TemporalAdjusters.lastDayOfMonth()),
                        "Monthly Report");
            case "YEAR":
                return new DateRange(
                        LocalDate.of(date.getYear(), 1, 1),
                        LocalDate.of(date.getYear(), 12, 31),
                        "Yearly Report");
            default:
                throw new IllegalArgumentException("Unknown report period: " + periodType);
        }
    }

    private String buildReportText() {
        StringBuilder report = new StringBuilder();
        report.append("LABORATORY CHEMICAL INVENTORY & MANAGEMENT SYSTEM\n");
        report.append("CHEMICAL INVENTORY REPORT\n");
        report.append("============================================================\n");
        report.append(displayedRange.label).append("\n");
        report.append("Date range: ").append(displayedRange.start.format(DISPLAY_DATE))
                .append(" - ").append(displayedRange.end.format(DISPLAY_DATE)).append("\n");
        report.append("Generated: ")
                .append(LocalDateTime.now().format(DISPLAY_TIMESTAMP)).append("\n");
        report.append("============================================================\n\n");

        report.append(String.format("%-9s | %-22s | %-13s | %-10s | %-5s | %-18s | %-14s | %s%n",
                "ID", "CHEMICAL", "CAS NUMBER", "QUANTITY", "UNIT",
                "LOCATION", "HAZARD", "DATE RECEIVED"));
        report.append("----------------------------------------------------------------------------------------------------------------\n");

        for (ChemicalRecord record : displayedRecords) {
            report.append(String.format("%-9s | %-22s | %-13s | %-10s | %-5s | %-18s | %-14s | %s%n",
                    shorten(record.id, 9), shorten(record.name, 22),
                    shorten(record.casNumber, 13), shorten(record.quantity, 10),
                    shorten(record.unit, 5), shorten(record.location, 18),
                    shorten(record.hazardClass, 14), record.dateReceived.format(DATE_FORMAT)));
        }

        if (displayedRecords.isEmpty()) {
            report.append("No chemical inventory records found for this period.\n");
        }
        report.append("----------------------------------------------------------------------------------------------------------------\n");
        report.append("TOTAL MATCHING RECORDS: ").append(displayedRecords.size()).append("\n");
        return report.toString();
    }

    private void saveReport() {
        try {
            Files.createDirectories(REPORT_DIR);
            String period = displayedRange.label.toLowerCase().replace(" ", "_");
            Path output = REPORT_DIR.resolve("chemical_report_" + period + "_"
                    + LocalDateTime.now().format(REPORT_TIMESTAMP) + ".txt");
            Files.write(output, buildReportText().getBytes(StandardCharsets.UTF_8));
            JOptionPane.showMessageDialog(frame,
                    "Report saved successfully:\n" + output.toAbsolutePath(),
                    "Report Saved", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            showFileError(ex);
        }
    }

    private void printReport() {
        try {
            boolean printed = inventoryTable.print(JTable.PrintMode.FIT_WIDTH,
                    new java.text.MessageFormat("Chemical Inventory Report"),
                    new java.text.MessageFormat("Page {0}"));
            if (printed) {
                JOptionPane.showMessageDialog(frame, "Print job sent successfully.");
            }
        } catch (java.awt.print.PrinterException ex) {
            JOptionPane.showMessageDialog(frame,
                    "Unable to print: " + ex.getMessage(),
                    "Print Error", JOptionPane.ERROR_MESSAGE);
        }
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

    private void showFileError(IOException ex) {
        JOptionPane.showMessageDialog(frame,
                "File operation failed:\n" + ex.getMessage(),
                "File Error", JOptionPane.ERROR_MESSAGE);
    }
}
