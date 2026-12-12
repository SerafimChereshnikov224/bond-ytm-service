package com.example.ytm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class YtmServiceTest {

    private final YtmService service = new YtmService();

    @Test
    @DisplayName("Text output contains the calculated yield")
    void printsTextReport() {
        String output = service.execute(new String[]{
                "--face", "1000", "--coupon", "8", "--m", "2", "--years", "5", "--price", "950", "--tax", "13"});

        assertTrue(output.startsWith("Bond YTM calculation"));
        assertTrue(output.contains("nominal YTM ................ 8.087539 %"));
        assertTrue(output.contains("effective YTM .............. 8.251059 %"));
    }

    @Test
    @DisplayName("JSON output is produced when --json is given")
    void printsJsonReport() {
        String output = service.execute(new String[]{
                "--face", "1000", "--coupon", "8", "--m", "2", "--years", "5", "--price", "950", "--json"});

        assertTrue(output.trim().startsWith("{"));
        assertTrue(output.contains("\"couponsPerYear\": 2"));
        assertTrue(output.contains("\"periods\": 10"));
    }

    @Test
    @DisplayName("Comma decimal separator is accepted")
    void acceptsCommaDecimalSeparator() {
        String output = service.execute(new String[]{"--price", "950,5", "--coupon", "8"});

        assertTrue(output.contains("purchase price ............. 950.5000"));
    }

    @Test
    @DisplayName("Defaults are applied when options are omitted")
    void appliesDefaults() {
        String output = service.execute(new String[]{});

        assertTrue(output.contains("face value ................. 1000.0000"));
        assertTrue(output.contains("coupons per year ........... 2"));
    }

    @Test
    @DisplayName("Unknown option is rejected")
    void rejectsUnknownOption() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.execute(new String[]{"--unknown", "1"}));

        assertEquals("unknown option --unknown", error.getMessage());
    }

    @Test
    @DisplayName("Missing option value is rejected")
    void rejectsMissingValue() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.execute(new String[]{"--face"}));

        assertEquals("missing value for --face", error.getMessage());
    }

    @Test
    @DisplayName("Non numeric value is rejected")
    void rejectsNonNumericValue() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.execute(new String[]{"--price", "abc"}));

        assertEquals("invalid number for --price: abc", error.getMessage());
    }
}
