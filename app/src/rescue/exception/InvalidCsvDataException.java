/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Brief Feature 6(f): invalid CSV data.
 */
package rescue.exception;

/**
 * Thrown when a row in a CSV file cannot be converted into an object.
 * It records the file name and line number so the user can find and fix the row.
 */
public class InvalidCsvDataException extends RescueSystemException {

    private final String fileName;
    private final int lineNumber;

    /**
     * Creates the exception for a bad row.
     *
     * @param fileName   name of the CSV file
     * @param lineNumber line number of the bad row (1 = header)
     * @param detail     what is wrong with the row
     */
    public InvalidCsvDataException(String fileName, int lineNumber, String detail) {
        super(fileName + " line " + lineNumber + ": " + detail);
        this.fileName = fileName;
        this.lineNumber = lineNumber;
    }

    /**
     * Creates the exception for a bad row, keeping the original cause.
     *
     * @param fileName   name of the CSV file
     * @param lineNumber line number of the bad row
     * @param detail     what is wrong with the row
     * @param cause      the exception raised while converting the row
     */
    public InvalidCsvDataException(String fileName, int lineNumber, String detail, Throwable cause) {
        super(fileName + " line " + lineNumber + ": " + detail, cause);
        this.fileName = fileName;
        this.lineNumber = lineNumber;
    }

    public String getFileName() {
        return this.fileName;
    }

    public int getLineNumber() {
        return this.lineNumber;
    }
}
