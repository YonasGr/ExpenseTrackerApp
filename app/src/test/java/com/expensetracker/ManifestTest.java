package com.expensetracker;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.File;

import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/** Guards the privacy promises of NFR-1 and NFR-3 (T-65) by reading the real manifest. */
public class ManifestTest {

    private static Document manifest() throws Exception {
        File file = new File("src/main/AndroidManifest.xml"); // Gradle runs tests in the module dir
        if (!file.exists()) {
            file = new File("app/src/main/AndroidManifest.xml"); // IDE run from the project root
        }
        assertTrue("Manifest not found at " + file.getAbsolutePath(), file.exists());
        return DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file);
    }

    @Test
    public void appRequestsNoPermissionsAtAll() throws Exception {
        NodeList permissions = manifest().getElementsByTagName("uses-permission");
        for (int i = 0; i < permissions.getLength(); i++) {
            String name = ((Element) permissions.item(i)).getAttribute("android:name");
            assertTrue("Unexpected permission " + name, !name.contains("INTERNET"));
        }
        assertEquals("The app is fully offline and needs no permissions", 0, permissions.getLength());
    }

    @Test
    public void appDoesNotAllowBackupOfItsData() throws Exception {
        Element application = (Element) manifest().getElementsByTagName("application").item(0);
        assertEquals("false", application.getAttribute("android:allowBackup"));
    }

    @Test
    public void onlyTheLauncherActivityIsExported() throws Exception {
        NodeList activities = manifest().getElementsByTagName("activity");
        int exported = 0;
        for (int i = 0; i < activities.getLength(); i++) {
            Element activity = (Element) activities.item(i);
            if ("true".equals(activity.getAttribute("android:exported"))) {
                exported++;
                assertEquals(".auth.SplashActivity", activity.getAttribute("android:name"));
            }
        }
        assertEquals(1, exported);
    }
}
