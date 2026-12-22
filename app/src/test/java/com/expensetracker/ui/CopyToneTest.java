package com.expensetracker.ui;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.File;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import org.junit.Test;

/**
 * Keeps the money copy factual and calm: no shaming or urgency words, and no exclamation marks
 * in user-visible strings. Variance is described with amounts, never with judgement.
 */
public class CopyToneTest {

    private static final String[] BANNED = {
            "overspent", "overspend", "blown", "reckless", "careless", "wasted", "wasteful",
            "guilty", "shame", "hurry", "last chance", "don't miss", "streak", "oops", "uh oh",
            "warning!", "danger"
    };

    private static final Pattern STRING =
            Pattern.compile("<string\\s+name=\"([^\"]+)\"[^>]*>(.*?)</string>", Pattern.DOTALL);

    private static File values(String name) {
        File file = new File("src/main/res/values/" + name); // Gradle runs tests in the module dir
        if (!file.exists()) {
            file = new File("app/src/main/res/values/" + name); // IDE run from the project root
        }
        assertTrue("Not found: " + file.getAbsolutePath(), file.exists());
        return file;
    }

    private static String read(String name) throws Exception {
        return new String(Files.readAllBytes(values(name).toPath()), StandardCharsets.UTF_8);
    }

    @Test
    public void noShamingOrUrgencyWords() throws Exception {
        for (String file : new String[] {"strings.xml", "strings_stitch.xml",
                "strings_ledger.xml"}) {
            Matcher m = STRING.matcher(read(file));
            while (m.find()) {
                String text = m.group(2).toLowerCase(Locale.ROOT);
                for (String word : BANNED) {
                    if (text.contains(word)) {
                        fail(file + " / " + m.group(1) + " uses \"" + word + "\"");
                    }
                }
            }
        }
    }

    @Test
    public void noExclamationMarksInStrings() throws Exception {
        for (String file : new String[] {"strings.xml", "strings_stitch.xml"}) {
            Matcher m = STRING.matcher(read(file));
            while (m.find()) {
                if (m.group(2).contains("!") && !m.group(2).contains("&#")
                        && !m.group(2).contains("&amp;")) {
                    fail(file + " / " + m.group(1) + " contains an exclamation mark");
                }
            }
        }
    }

    @Test
    public void budgetWarningStatesTheAmountAboveTheLimit() throws Exception {
        String xml = read("strings.xml");
        Matcher m = Pattern.compile(
                "name=\"budget_warning_message\">(.*?)</string>", Pattern.DOTALL).matcher(xml);
        assertTrue(m.find());
        assertTrue("The warning must show how far above the limit the entry would go",
                m.group(1).contains("%4$s"));
    }
}
