/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * One data line read from a CSV file, with its file name and line number.
 */
package rescue.io;

import rescue.exception.InvalidCsvDataException;

/**
 * One line of a CSV file. It remembers where it came from so that any error
 * can be reported as "file line N: problem".
 */
public class CsvRow {

    private final String fileName;
    private final int lineNumber;
    private final String line;

    /**
     * @param fileName   name of the file the line came from
     * @param lineNumber line number in the file (the header is line 1)
     * @param line       the raw text of the line
     */
    public CsvRow(String fileName, int lineNumber, String line) {
        this.fileName = fileName;
        this.lineNumber = lineNumber;
        this.line = line;
    }

    public String getFileName() {
        return this.fileName;
    }

    public int getLineNumber() {
        return this.lineNumber;
    }

    public String getLine() {
        return this.line;
    }

    /**
     * Splits the line into fields and checks the number of columns.
     *
     * @param expectedColumns how many columns the row must have
     * @return the field values
     * @throws InvalidCsvDataException if the line cannot be parsed or has the wrong number of columns
     */
    public String[] getFields(int expectedColumns) throws InvalidCsvDataException {
        String[] fields;
        try {
            fields = CsvUtil.parseLine(this.line);
        } catch (IllegalArgumentException e) {
            throw error(e.getMessage());
        }
        if (fields.length != expectedColumns) {
            throw error("expected " + expectedColumns + " columns but found " + fields.length);
        }
        return fields;
    }

    /**
     * @param detail what is wrong with this row
     * @return an exception that points at this row
     */
    public InvalidCsvDataException error(String detail) {
        return new InvalidCsvDataException(this.fileName, this.lineNumber, detail);
    }
}
