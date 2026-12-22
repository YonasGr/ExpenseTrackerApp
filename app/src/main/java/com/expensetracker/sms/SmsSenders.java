package com.expensetracker.sms;

import androidx.annotation.Nullable;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Which bank or wallet a sender name belongs to. Names are as phones show them, from Odit's public list. */
final class SmsSenders {

    private static final String[][] PROVIDERS = {
            {"telebirr", "127", "telebirr", "+251127"}, {"M-PESA", "mpesa"},
            {"CBE Birr", "cbebirr"}, {"Apollo", "apollo"},
            {"COOPay Ebirr", "coopayebirr", "coopay_e-bi", "coopay_ebir", "836"},
            {"Kaafi Ebirr", "ebirr", "602"}, {"HalalPay", "halalpay"},
            {"CBE", "cbe", "889"}, {"BOA", "boa"}, {"Zemen Bank", "zemenbank"},
            {"Awash Bank", "awashbank"},
            {"Dashen Bank", "dashenbank", "dbsuperapp"}, {"Enat Bank", "enatbank"},
            {"Amhara Bank", "amharabank"}, {"Nib Bank", "nib"}, {"Berhan Bank", "berhanbank"},
            {"Hibret Bank", "hibretbank", "unitedbank", "8818"}, {"Ahadu Bank", "ahadubank"},
            {"Hijra Bank", "hijrabank"}, {"Coopbank", "cbo"},
            {"Oromia Bank", "oromiabank", "oib"}, {"Abay Bank", "abaybank"},
            {"Wegagen Bank", "wegagenbank"}, {"ZamZam Bank", "zamzambank"},
            {"Tsehay Bank", "tsehaybank"}, {"Bunna Bank", "bunnabank"},
            {"Siinqee Bank", "siinqeebank"}, {"Anbesa Bank", "anbesabank", "lib"},
            {"Tsedey Bank", "tsedeybank"}, {"Global Bank", "gbe", "dgb"},
            {"Gadaa Bank", "gadaabank"}, {"Addis Bank", "addisbank"},
            {"Siket Bank", "siketbank"}, {"Goh Betoch Bank", "gohbank"},
            {"Rammis Bank", "rammisbank"}, {"Sidama Bank", "sidamabank", "sidama"},
            {"Omo Bank", "omobank"}, {"Shabelle Bank", "shabelleba"}};

    private static final Map<String, String> BY_SENDER = new HashMap<>();

    static {
        for (String[] row : PROVIDERS) {
            for (int i = 1; i < row.length; i++) {
                BY_SENDER.put(row[i], row[0]);
            }
        }
    }

    private SmsSenders() {
    }

    /** The provider's name, or null when the sender is not a bank or wallet. */
    @Nullable
    static String nameFor(@Nullable String sender) {
        if (sender == null) {
            return null;
        }
        return BY_SENDER.get(sender.toLowerCase(Locale.ROOT).replaceAll("[\\s-]+", ""));
    }
}
