# Laboratory Chemical Inventory & Management System

A dependency-free Java console module for filtering chemical inventory records by day, week, month, and year, then printing or saving the report.

## Requirements
- Java 8 or newer
- No database, SQL, CSV, or external libraries; records are stored in `data/chemicals.txt`.
- Report output is saved as plain text under `reports/`.

## Run
```bash
javac ChemicalInventoryReports.java
java ChemicalInventoryReports
```

A sample `data/chemicals.txt` is included. If the file is missing, the program creates sample records automatically. Edit the text file to add or change records.

## Text file format
Each record is one line, with fields separated by a pipe:
```
ID|Chemical Name|CAS Number|Quantity|Unit|Storage Location|Hazard Class|Date Received
```
Use ISO date format `yyyy-MM-dd` for the final field. Avoid the pipe character in field values.

## Report date rules
- Day: records received on the selected calendar date.
- Week: Monday through Sunday of the selected date's week.
- Month: all records in the selected calendar month.
- Year: all records in the selected calendar year.

The report includes the selected period, generated timestamp, matching records, and total matching record count. It is printed to the console and written to a timestamped text report.
