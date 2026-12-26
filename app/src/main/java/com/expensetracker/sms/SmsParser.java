package com.expensetracker.sms;

import androidx.annotation.Nullable;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.TimeZone;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads transaction texts from Ethiopian banks and wallets. It only accepts shapes it knows;
 * anything else returns null, so an unknown message is never guessed into a wrong amount.
 * Pure Java on purpose: no Android classes, so it is easy to test.
 */
public final class SmsParser {

    /** One recognised transaction. Amount is the full cost, fees and VAT included. */
    public static final class Parsed {
        public final String source;
        public final boolean income;
        public final double amount;
        @Nullable public final String reference;
        @Nullable public final String counterparty;
        /** Time in the message, or 0 when the bank does not send one. */
        public final long occurredAt;
        @Nullable public final Double balanceAfter;

        Parsed(String source, boolean income, double amount, @Nullable String reference,
                @Nullable String counterparty, long occurredAt, @Nullable Double balanceAfter) {
            this.source = source;
            this.income = income;
            this.amount = amount;
            this.reference = reference;
            this.counterparty = counterparty;
            this.occurredAt = occurredAt;
            this.balanceAfter = balanceAfter;
        }
    }

    private static final String AMT = "ETB\\s*([\\d,]+(?:\\.\\d+)?)";
    private static final String WHEN = "(\\d{2}/\\d{2}/\\d{4} \\d{2}:\\d{2}:\\d{2})";

    private static final Pattern TB_OUT = Pattern.compile(
            "You have transferred " + AMT + " to (.+?) \\(.*?\\) on " + WHEN);
    private static final Pattern TB_BANK = Pattern.compile(
            "You have transferred " + AMT + " successfully from your telebirr account \\d+ to (.+?) account number \\d+ on "
                    + WHEN);
    private static final Pattern TB_IN = Pattern.compile(
            "has been credited with " + AMT + " on " + WHEN);
    private static final Pattern TB_REF = Pattern.compile("(?:telebirr )?transaction number is ([A-Z0-9]+)");
    private static final Pattern TB_FEE = Pattern.compile("service fee is\\s+" + AMT);
    private static final Pattern TB_VAT = Pattern.compile("VAT on the service fee is\\s+" + AMT);
    private static final Pattern BALANCE = Pattern.compile(
            "current[^.]*?balance is\\s+" + AMT, Pattern.CASE_INSENSITIVE);

    private static final Pattern CBE_OUT = Pattern.compile(
            "successfully transferred " + AMT + " from account \\S+ to account \\S+(?: \\((.+?)\\))?");
    private static final Pattern CBE_DEBIT = Pattern.compile("A debit transaction of " + AMT + " has occurred");
    private static final Pattern CBE_IN = Pattern.compile(
            "You have received " + AMT + " from account \\S+(?: \\((.+?)\\))?");
    private static final Pattern CBE_TRANSFERED = Pattern.compile(
            "You have transfer+ed " + AMT + " to (.+?) on " + "(\\d{2}/\\d{2}/\\d{4}) at (\\d{2}:\\d{2}:\\d{2})");
    private static final Pattern CBE_DEBITED = Pattern.compile(
            "has been debited with " + AMT, Pattern.CASE_INSENSITIVE);
    private static final Pattern CBE_CREDITED = Pattern.compile(
            "has been credited with " + AMT + "(?: from (.+?),)?", Pattern.CASE_INSENSITIVE);
    private static final Pattern CBE_WHEN = Pattern.compile(
            "(\\d{2}/\\d{2}/\\d{4}) at (\\d{2}:\\d{2}:\\d{2})");
    private static final Pattern CBE_TOTAL = Pattern.compile("with (?:a )?total of\\s+" + AMT);
    private static final Pattern[] CBE_REFS = {
            Pattern.compile("Ref No (FT[A-Za-z0-9]+)"),
            Pattern.compile("[?&]id=([A-Za-z0-9]+)"),
            Pattern.compile("BranchReceipt/([A-Za-z0-9]+)"),
            Pattern.compile("mbreciept\\.cbe\\.com\\.et/(\\S+)")};
    private static final Pattern GENERIC_AMOUNT = Pattern.compile(
            "(?:ETB|Birr|Br\\.?)\\s*([\\d,]+(?:\\.\\d+)?)", Pattern.CASE_INSENSITIVE);
    private static final Pattern GENERIC_OUT = Pattern.compile(
            "debited|withdr[ae]w|withdrawn|payment of|purchase|paid", Pattern.CASE_INSENSITIVE);
    private static final Pattern GENERIC_IN = Pattern.compile(
            "credited|deposited|deposit of|received", Pattern.CASE_INSENSITIVE);
    private static final Pattern GENERIC_REF = Pattern.compile(
            "(?:ref(?:erence)?(?:\\s*(?:no|number|#))?|txn id|transaction (?:id|number))\\s*[:.]?\\s*([A-Za-z0-9]{6,})",
            Pattern.CASE_INSENSITIVE);

    private SmsParser() {
    }

    @Nullable
    public static Parsed parse(@Nullable String sender, @Nullable String body) {
        // Wording alone is easy to fake, so only known bank and wallet senders are trusted.
        if (body == null || SmsSenders.nameFor(sender) == null) {
            return null;
        }
        String text = body.replaceAll("\\s+", " ").trim();
        Parsed result = null;
        if (text.contains("Thank you for using telebirr") || text.contains("transactioninfo.ethiotelecom.et")) {
            result = telebirr(text);
        } else if (text.contains("Banking with CBE")) {
            result = cbe(text);
        }
        return result != null ? result : generic(sender, text);
    }

    /**
     * Cautious reading for banks whose exact wording is not known yet. Needs a known bank sender, an
     * ETB amount, and clear evidence of one direction. Anything ambiguous is ignored.
     */
    @Nullable
    private static Parsed generic(@Nullable String sender, String t) {
        String name = SmsSenders.nameFor(sender);
        if (name == null) {
            return null;
        }
        boolean out = GENERIC_OUT.matcher(t).find();
        boolean in = GENERIC_IN.matcher(t).find();
        if (out == in) {
            return null;
        }
        Matcher m = GENERIC_AMOUNT.matcher(t);
        while (m.find()) {
            String before = t.substring(Math.max(0, m.start() - 30), m.start()).toLowerCase(java.util.Locale.ROOT);
            if (!before.contains("balance")) {
                return new Parsed(name + " (auto)", in, round(money(m.group(1))), first(GENERIC_REF, t),
                        null, 0L, balance(t));
            }
        }
        return null;
    }

    @Nullable
    private static Parsed telebirr(String t) {
        Matcher m;
        boolean income = false;
        String who = null;
        if ((m = TB_OUT.matcher(t)).find()) {
            who = m.group(2).trim();
        } else if ((m = TB_BANK.matcher(t)).find()) {
            who = m.group(2).trim();
        } else if ((m = TB_IN.matcher(t)).find()) {
            income = true;
        } else {
            return null;
        }
        double amount = money(m.group(1));
        long when = time(m.group(m.groupCount())); // the date is the last group in every shape
        if (!income) {
            amount += fee(TB_FEE, t) + fee(TB_VAT, t);
        }
        return new Parsed("telebirr", income, round(amount), first(TB_REF, t), who, when, balance(t));
    }

    @Nullable
    private static Parsed cbe(String t) {
        Matcher m;
        boolean income = false;
        String who = null;
        long when = 0L;
        if ((m = CBE_TRANSFERED.matcher(t)).find()) {
            who = m.group(2).trim();
            when = time(m.group(3) + " " + m.group(4));
        } else if ((m = CBE_OUT.matcher(t)).find() || (m = CBE_DEBIT.matcher(t)).find()
                || (m = CBE_DEBITED.matcher(t)).find()) {
            who = m.groupCount() >= 2 ? m.group(2) : null;
        } else if ((m = CBE_IN.matcher(t)).find() || (m = CBE_CREDITED.matcher(t)).find()) {
            income = true;
            who = m.groupCount() >= 2 ? m.group(2) : null;
        } else {
            return null;
        }
        double amount = money(m.group(1));
        Matcher date = CBE_WHEN.matcher(t);
        if (when == 0L && date.find()) {
            when = time(date.group(1) + " " + date.group(2));
        }
        Matcher total = CBE_TOTAL.matcher(t);
        if (!income && total.find()) {
            amount = money(total.group(1)); // includes service charge, VAT and levy
        }
        String ref = null;
        for (Pattern p : CBE_REFS) {
            ref = first(p, t);
            if (ref != null) {
                break;
            }
        }
        return new Parsed("cbe", income, round(amount), ref, who, when, balance(t));
    }

    private static double fee(Pattern p, String t) {
        Matcher m = p.matcher(t);
        return m.find() ? money(m.group(1)) : 0;
    }

    @Nullable
    private static String first(Pattern p, String t) {
        Matcher m = p.matcher(t);
        return m.find() ? m.group(1) : null;
    }

    @Nullable
    private static Double balance(String t) {
        Matcher m = BALANCE.matcher(t);
        return m.find() ? money(m.group(1)) : null;
    }

    private static double money(String s) {
        return Double.parseDouble(s.replace(",", ""));
    }

    private static double round(double v) {
        return Math.round(v * 100) / 100.0;
    }

    private static long time(String s) {
        try {
            SimpleDateFormat f = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.US);
            f.setTimeZone(TimeZone.getTimeZone("Africa/Addis_Ababa"));
            return f.parse(s).getTime();
        } catch (ParseException | NullPointerException e) {
            return 0L;
        }
    }
}
