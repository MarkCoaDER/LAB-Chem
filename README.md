# Laboratory Chemical Inventory & Management System

A dependency-free Java Swing application for viewing chemical inventory records and filtering reports by day, week, month, or year. Inventory data and generated reports use plain text files only.

## Requirements
- Java JDK 8 or newer
- No database, SQL, CSV, or external libraries
- Inventory file: `data/chemicals.txt`
- Generated reports: `reports/`

## Run
Open a terminal in the project folder and run:

```bash
javac ChemicalInventoryReports.java
java ChemicalInventoryReports
```

The program opens a desktop window with Daily, Weekly, Monthly, Yearly, Today, and Show All buttons. Select a reference date with the date spinner, then click the period button. Use Save TXT Report to save the currently displayed results, or Print Report to send the displayed table to a printer.

## Text file format
Each record is one line, with fields separated by a pipe:

```
ID|Chemical Name|CAS Number|Quantity|Unit|Storage Location|Hazard Class|Date Received
```

Use ISO date format `yyyy-MM-dd` for the final field. Avoid the pipe character in field values. A sample `data/chemicals.txt` is included; if the file is missing, sample data is created automatically.

## Date filtering rules
- Daily: selected calendar date
- Weekly: Monday through Sunday of the selected date's week
- Monthly: the full selected calendar month
- Yearly: January 1 through December 31 of the selected year

Reports are filtered by the `Date Received` field.
