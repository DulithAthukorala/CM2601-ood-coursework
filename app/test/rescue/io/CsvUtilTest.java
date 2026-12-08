/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Unit tests for CSV escaping and parsing.
 */
package rescue.io;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CsvUtilTest {

    @Test
    @DisplayName("FT-01 Fields with commas and quotes survive a write/read round trip")
    void roundTrip() {
        String line = CsvUtil.join("INC-0001", "Union Street, \"the roof\"", "", "Plain");
        assertEquals("INC-0001,\"Union Street, \"\"the roof\"\"\",,Plain", line);
        assertArrayEquals(new String[] {"INC-0001", "Union Street, \"the roof\"", "", "Plain"},
                CsvUtil.parseLine(line));
    }

    @Test
    @DisplayName("FT-02 A line with an unclosed quote is rejected")
    void unclosedQuote() {
        assertThrows(IllegalArgumentException.class, () -> CsvUtil.parseLine("a,\"b,c"));
    }
}
