import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JDialog;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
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
    private JLabel selectedDateLabel;
    private LocalDate selectedDate = LocalDate.now();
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

        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        filterPanel.setBorder(BorderFactory.createTitledBorder("Filter Inventory Records"));

        filterPanel.add(new JLabel("Select date:"));
        selectedDateLabel = new JLabel(selectedDate.format(
                DateTimeFormatter.ofPattern("MMMM dd, yyyy")));
        selectedDateLabel.setFont(new Font("Arial", Font.BOLD, 14));
        selectedDateLabel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(java.awt.Color.GRAY),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        filterPanel.add(selectedDateLabel);

        JButton calendarButton = new JButton("Open Calendar");
        calendarButton.addActionListener(e -> openCalendar());
        filterPanel.add(calendarButton);

        JButton periodButton = new JButton("Select Period ▼");
        JPopupMenu periodMenu = new JPopupMenu();
        JMenuItem todayItem = new JMenuItem("Today");
        todayItem.addActionListener(e -> {
            selectedDate = LocalDate.now();
            updateSelectedDateLabel();
            filterRecords("DAY");
        });
        JMenuItem weekItem = new JMenuItem("This Week");
        weekItem.addActionListener(e -> {
            selectedDate = LocalDate.now();
            updateSelectedDateLabel();
            filterRecords("WEEK");
        });
        JMenuItem monthItem = new JMenuItem("This Month");
        monthItem.addActionListener(e -> {
            selectedDate = LocalDate.now();
            updateSelectedDateLabel();
            filterRecords("MONTH");
        });
        JMenuItem yearItem = new JMenuItem("This Year");
        yearItem.addActionListener(e -> {
            selectedDate = LocalDate.now();
            updateSelectedDateLabel();
            filterRecords("YEAR");
        });
        JMenuItem allItem = new JMenuItem("Show All Records");
        allItem.addActionListener(e -> showAllRecords());
        periodMenu.add(todayItem);
        periodMenu.add(weekItem);
        periodMenu.add(monthItem);
        periodMenu.add(yearItem);
        periodMenu.addSeparator();
        periodMenu.add(allItem);
        periodButton.addActionListener(e ->
                periodMenu.show(periodButton, 0, periodButton.getHeight()));
        filterPanel.add(periodButton);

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
        JButton exportPdfButton = new JButton("Export PDF");
        exportPdfButton.addActionListener(e -> exportPdfReport());
        actionPanel.add(exportPdfButton);
        bottomPanel.add(actionPanel, BorderLayout.EAST);

        mainPanel.add(bottomPanel, BorderLayout.SOUTH);
        frame.add(mainPanel, BorderLayout.CENTER);

        showAllRecords();
        frame.setVisible(true);
    }

    private void updateSelectedDateLabel() {
        selectedDateLabel.setText(selectedDate.format(
                DateTimeFormatter.ofPattern("MMMM dd, yyyy")));
    }

    private void openCalendar() {
        final JDialog dialog = new JDialog(frame, "Choose a Date", true);
        final LocalDate[] visibleMonth = { selectedDate.withDayOfMonth(1) };
        JPanel calendar = new JPanel(new BorderLayout(8, 8));
        calendar.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel monthHeader = new JPanel(new BorderLayout());
        JButton previous = new JButton("<");
        JButton next = new JButton(">");
        JLabel monthTitle = new JLabel("", SwingConstants.CENTER);
        monthTitle.setFont(new Font("Arial", Font.BOLD, 16));
        monthHeader.add(previous, BorderLayout.WEST);
        monthHeader.add(monthTitle, BorderLayout.CENTER);
        monthHeader.add(next, BorderLayout.EAST);
        calendar.add(monthHeader, BorderLayout.NORTH);

        JPanel daysPanel = new JPanel(new java.awt.GridLayout(0, 7, 4, 4));
        calendar.add(daysPanel, BorderLayout.CENTER);

        Runnable refreshCalendar = () -> {
            monthTitle.setText(visibleMonth[0].format(
                    DateTimeFormatter.ofPattern("MMMM yyyy")));
            daysPanel.removeAll();
            String[] weekdays = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};
            for (String weekday : weekdays) {
                JLabel label = new JLabel(weekday, SwingConstants.CENTER);
                label.setFont(new Font("Arial", Font.BOLD, 12));
                daysPanel.add(label);
            }

            LocalDate first = visibleMonth[0];
            int offset = first.getDayOfWeek().getValue() - 1;
            for (int i = 0; i < offset; i++) {
                daysPanel.add(new JLabel(""));
            }

            int daysInMonth = first.lengthOfMonth();
            for (int day = 1; day <= daysInMonth; day++) {
                final LocalDate date = first.withDayOfMonth(day);
                JButton dayButton = new JButton(String.valueOf(day));
                if (date.equals(selectedDate)) {
                    dayButton.setFont(dayButton.getFont().deriveFont(Font.BOLD));
                    dayButton.setBackground(new java.awt.Color(190, 220, 255));
                }
                dayButton.addActionListener(e -> {
                    selectedDate = date;
                    updateSelectedDateLabel();
                    filterRecords("DAY");
                    dialog.dispose();
                });
                daysPanel.add(dayButton);
            }
            daysPanel.revalidate();
            daysPanel.repaint();
            dialog.pack();
        };

        previous.addActionListener(e -> {
            visibleMonth[0] = visibleMonth[0].minusMonths(1);
            refreshCalendar.run();
        });
        next.addActionListener(e -> {
            visibleMonth[0] = visibleMonth[0].plusMonths(1);
            refreshCalendar.run();
        });

        refreshCalendar.run();
        dialog.setContentPane(calendar);
        dialog.setMinimumSize(new java.awt.Dimension(330, 300));
        dialog.setLocationRelativeTo(frame);
        dialog.setVisible(true);
    }

    private LocalDate getSelectedDate() {
        return selectedDate;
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

    private void exportPdfReport() {
        try {
            Files.createDirectories(REPORT_DIR);
            String period = displayedRange.label.toLowerCase().replace(" ", "_");
            Path output = REPORT_DIR.resolve("chemical_report_" + period + "_"
                    + LocalDateTime.now().format(REPORT_TIMESTAMP) + ".pdf");
            writeSimplePdf(output, buildReportText());
            JOptionPane.showMessageDialog(frame,
                    "PDF report exported successfully:\n" + output.toAbsolutePath(),
                    "PDF Export Complete", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            showFileError(ex);
        }
    }

    // Creates a basic multi-page PDF using only Java standard-library classes.
    private static void writeSimplePdf(Path output, String reportText) throws IOException {
        List<String> lines = new ArrayList<String>();
        for (String line : reportText.split("\\R")) {
            String safe = line.replace("\t", "    ");
            // Built-in PDF Helvetica uses WinAnsi; replace unsupported characters safely.
            safe = safe.replaceAll("[^\\x20-\\x7E]", "?");
            while (safe.length() > 95) {
                lines.add(safe.substring(0, 95));
                safe = safe.substring(95);
            }
            lines.add(safe);
        }

        List<List<String>> pages = new ArrayList<List<String>>();
        for (int i = 0; i < lines.size(); i += 48) {
            pages.add(new ArrayList<String>(lines.subList(i, Math.min(i + 48, lines.size()))));
        }
        if (pages.isEmpty()) pages.add(new ArrayList<String>());

        List<String> objects = new ArrayList<String>();
        int pageCount = pages.size();
        int fontObject = 3 + pageCount * 2;
        objects.add("<< /Type /Catalog /Pages 2 0 R >>");
        StringBuilder kids = new StringBuilder();
        for (int i = 0; i < pageCount; i++) {
            kids.append(3 + i * 2).append(" 0 R ");
        }
        objects.add("<< /Type /Pages /Kids [" + kids + "] /Count " + pageCount + " >>");

        for (int i = 0; i < pageCount; i++) {
            int pageObject = 3 + i * 2;
            int contentObject = pageObject + 1;
            StringBuilder stream = new StringBuilder();
            stream.append("BT\\n/F1 9 Tf\\n40 800 Td\\n12 TL\\n");
            for (String line : pages.get(i)) {
                stream.append("(").append(escapePdfText(line)).append(") Tj\\nT*\\n");
            }
            stream.append("ET");
            byte[] streamBytes = stream.toString().getBytes(StandardCharsets.US_ASCII);
            objects.add("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 842] "
                    + "/Resources << /Font << /F1 " + fontObject + " 0 R >> >> "
                    + "/Contents " + contentObject + " 0 R >>");
            objects.add("<< /Length " + streamBytes.length + " >>\\nstream\\n"
                    + stream + "\\nendstream");
        }
        objects.add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>");

        java.io.ByteArrayOutputStream pdf = new java.io.ByteArrayOutputStream();
        pdf.write("%PDF-1.4\\n".getBytes(StandardCharsets.US_ASCII));
        List<Integer> offsets = new ArrayList<Integer>();
        offsets.add(0);
        for (int i = 0; i < objects.size(); i++) {
            offsets.add(pdf.size());
            pdf.write(((i + 1) + " 0 obj\\n" + objects.get(i) + "\\nendobj\\n")
                    .getBytes(StandardCharsets.US_ASCII));
        }
        int xrefOffset = pdf.size();
        StringBuilder xref = new StringBuilder();
        xref.append("xref\\n0 ").append(objects.size() + 1).append("\\n");
        xref.append("0000000000 65535 f \\n");
        for (int i = 1; i < offsets.size(); i++) {
            xref.append(String.format("%010d 00000 n \\n", offsets.get(i)));
        }
        xref.append("trailer\\n<< /Size ").append(objects.size() + 1)
                .append(" /Root 1 0 R >>\\nstartxref\\n")
                .append(xrefOffset).append("\\n%%EOF");
        pdf.write(xref.toString().getBytes(StandardCharsets.US_ASCII));
        Files.write(output, pdf.toByteArray());
    }

    private static String escapePdfText(String value) {
        return value.replace("\\\\", "\\\\\\\\")
                .replace("(", "\\\\(").replace(")", "\\\\)");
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
