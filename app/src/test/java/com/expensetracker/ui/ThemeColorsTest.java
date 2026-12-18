package com.expensetracker.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.util.Map;
import java.util.TreeMap;

import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.Test;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/**
 * Both palettes stay complete and readable (T-17, NFR-6). Cards are opaque in the Stitch design, but
 * each text color is still measured over every surface it can land on, including the tinted containers.
 */
public class ThemeColorsTest {

    private static final double MIN_TEXT_CONTRAST = 4.5; // WCAG AA for normal text

    private static final String[] TEXT_COLORS = {
            "on_surface", "on_surface_variant", "accent", "income", "negative", "budget_warn"};

    @Test
    public void lightAndDarkNameTheSameColors() throws Exception {
        assertEquals(colors("values").keySet(), colors("values-night").keySet());
    }

    @Test
    public void textIsReadableOnEverySurfaceInTheLightTheme() throws Exception {
        assertReadable(colors("values"), "light");
    }

    @Test
    public void textIsReadableOnEverySurfaceInTheDarkTheme() throws Exception {
        assertReadable(colors("values-night"), "dark");
    }

    private static void assertReadable(Map<String, Integer> palette, String theme) {
        Map<String, Integer> surfaces = new TreeMap<>();
        for (String background : new String[] {"bg_top", "bg_bottom"}) {
            int card = over(palette.get("glass"), palette.get(background));
            surfaces.put("card over " + background, card);
            surfaces.put("field over " + background, over(palette.get("glass_strong"), card));
        }
        for (String name : new String[] {"surface", "tile", "warm", "warm_light", "container_low", "container", "track"}) {
            surfaces.put(name, palette.get(name));
        }
        for (String text : TEXT_COLORS) {
            for (Map.Entry<String, Integer> surface : surfaces.entrySet()) {
                double ratio = contrast(palette.get(text), surface.getValue());
                assertTrue(theme + ": " + text + " on " + surface.getKey() + " is only "
                        + ratio + ":1", ratio >= MIN_TEXT_CONTRAST);
            }
        }
        String[][] pairs = {
                {"on_primary_container", "primary_container"},
                {"on_income_container", "income_container"},
                {"on_error_container", "error_container"},
                {"on_warning_container", "warning_container"},
                {"on_secondary_container", "secondary_container"},
                {"on_tertiary_container", "tertiary_container"},
                {"on_secondary_container", "warm"}};
        for (String[] pair : pairs) {
            double ratio = contrast(palette.get(pair[0]), palette.get(pair[1]));
            assertTrue(theme + ": " + pair[0] + " on " + pair[1] + " is only " + ratio + ":1",
                    ratio >= MIN_TEXT_CONTRAST);
        }
        double buttons = contrast(palette.get("on_primary"), palette.get("primary"));
        assertTrue(theme + ": button text is only " + buttons + ":1", buttons >= MIN_TEXT_CONTRAST);
    }

    private static Map<String, Integer> colors(String folder) throws Exception {
        File file = new File("src/main/res/" + folder + "/colors.xml"); // Gradle: module dir
        if (!file.exists()) {
            file = new File("app/src/main/res/" + folder + "/colors.xml"); // IDE: project root
        }
        assertTrue("Not found: " + file.getAbsolutePath(), file.exists());
        NodeList nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
                .getElementsByTagName("color");
        Map<String, Integer> colors = new TreeMap<>();
        for (int i = 0; i < nodes.getLength(); i++) {
            Element color = (Element) nodes.item(i);
            colors.put(color.getAttribute("name"), parse(color.getTextContent().trim()));
        }
        return colors;
    }

    /** {@code #RRGGBB} or {@code #AARRGGBB} as an ARGB int. */
    private static int parse(String hex) {
        long value = Long.parseLong(hex.substring(1), 16);
        return (int) (hex.length() == 7 ? value | 0xFF000000L : value);
    }

    /** {@code top} drawn over the opaque {@code bottom}. */
    private static int over(int top, int bottom) {
        double alpha = ((top >>> 24) & 0xFF) / 255.0;
        int result = 0xFF000000;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int channel = (int) Math.round(alpha * ((top >> shift) & 0xFF)
                    + (1 - alpha) * ((bottom >> shift) & 0xFF));
            result |= channel << shift;
        }
        return result;
    }

    private static double contrast(int a, int b) {
        double la = luminance(a);
        double lb = luminance(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }

    private static double luminance(int color) {
        return 0.2126 * linear((color >> 16) & 0xFF) + 0.7152 * linear((color >> 8) & 0xFF)
                + 0.0722 * linear(color & 0xFF);
    }

    private static double linear(int channel) {
        double c = channel / 255.0;
        return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }
}
