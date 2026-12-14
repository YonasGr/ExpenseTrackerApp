package com.expensetracker.ui;

import static com.expensetracker.ui.AmountParser.Error;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class AmountParserTest {

    @Test
    public void acceptsValidAmounts() {
        assertEquals(1250.5, AmountParser.parse("1250.5").value, 0.0);
        assertEquals(0.01, AmountParser.parse("0.01").value, 0.0);
        assertEquals(999999.99, AmountParser.parse("999999.99").value, 0.0);
        assertEquals(5.0, AmountParser.parse(" 5. ").value, 0.0);
        assertEquals(0.5, AmountParser.parse(".5").value, 0.0);
        assertEquals(12.5, AmountParser.parse("12.500").value, 0.0);
        assertTrue(AmountParser.parse("10").isValid());
    }

    @Test
    public void rejectsEmpty() {
        assertEquals(Error.EMPTY, AmountParser.parse("").error);
        assertEquals(Error.EMPTY, AmountParser.parse("   ").error);
        assertEquals(Error.EMPTY, AmountParser.parse(null).error);
    }

    @Test
    public void rejectsNonNumeric() {
        for (String bad : new String[] {"abc", "1,250", "1e3", "12abc", ".", "--5", "1.2.3", "٣"}) {
            assertEquals(bad, Error.NOT_A_NUMBER, AmountParser.parse(bad).error);
        }
    }

    @Test
    public void rejectsZeroAndNegative() {
        assertEquals(Error.NOT_POSITIVE, AmountParser.parse("0").error);
        assertEquals(Error.NOT_POSITIVE, AmountParser.parse("0.00").error);
        assertEquals(Error.NOT_POSITIVE, AmountParser.parse("-5").error);
    }

    @Test
    public void rejectsMoreThanTwoDecimals() {
        assertEquals(Error.TOO_MANY_DECIMALS, AmountParser.parse("1.005").error);
    }

    @Test
    public void rejectsAmountsAboveTheLimit() {
        assertEquals(Error.TOO_LARGE, AmountParser.parse("1000000000").error);
        assertTrue(AmountParser.parse("999999999.99").isValid());
    }

    @Test
    public void inputTextRoundTripsWithoutGroupingOrExponent() {
        assertEquals("1250.5", AmountParser.toInputText(1250.5));
        assertEquals("100", AmountParser.toInputText(100.0));
        assertEquals("0.01", AmountParser.toInputText(0.01));
    }
}
