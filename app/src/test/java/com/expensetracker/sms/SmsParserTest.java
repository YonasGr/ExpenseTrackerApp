package com.expensetracker.sms;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class SmsParserTest {

    private static final String SEND = "Dear ABEBE \nYou have transferred ETB 15.00 to Kedir Hussen (2519****8807) on 23/11/2026 18:46:37. "
            + "Your transaction number is DKN5AB1C01. The service fee is  ETB 0.87 and  15% VAT on the service fee is ETB 0.13. "
            + "Your current E-Money Account  balance is ETB 1,159.43. To download please click https://transactioninfo.ethiotelecom.et/receipt/DKN5AB1C01.\n\nThank you for using telebirr\nEthio telecom";
    private static final String CASH_IN = "Dear ABEBE\nYour telebirr account  251900001111 has been credited with ETB 9,706.00 on 24/11/2026 20:20:57 via telebirr agent 12345. "
            + "Your transaction number is DKO6AB9C09. Your current balance is ETB 10,432.43. \nThank you for using telebirr\nEthio telecom";
    private static final String BANK = "Dear ABEBE\nYou have transferred ETB 4,500.00 successfully from your telebirr account 251900001111 to Awash International Bank S C account number 013200000005678 on 24/11/2026 20:22:40. "
            + "Your telebirr transaction number is DKO7AC0C10 and your bank transaction number is 111a00b00c0000zZ. The service fee is  ETB 7.83 and  15% VAT on the service fee is ETB 1.17. Your current balance is ETB 5,923.43. https://transactioninfo.ethiotelecom.et/receipt/DKO7AC0C10\nThank you for using telebirr";
    private static final String CBE_IN = "Dear Abebe Kebede You have received ETB 5,000.00 from account 1********2202 (Biniam Mulugeta) to your account 1********4321. Your current balance is ETB 5,458.16. Thanks for Banking with CBE. https://mbreciept.cbe.com.et/v2-Tok1  for feedback: https://forms.gle/x";
    private static final String CBE_OUT = "Dear Abebe You have successfully transferred ETB 3,480.00 from account 1********4321 to account 1********4404 (Lemma Trading Plc). Service charge of ETB 1.00 and VAT(15%) of ETB 0.15 and Disaster Recovery(5%) of 0.05 with total of ETB 3,481.20. Your current balance is ETB 1,976.96. Thanks for Banking with CBE. https://mbreciept.cbe.com.et/v2-Tok2  for feedback";
    private static final String CBE_DEBIT = "Dear Abebe A debit transaction of ETB 1,960.00 has occurred on your account 1********4321. Service charge of ETB 10.00 and VAT(15%) of ETB 1.50 and Disaster Recovery(5%) of 0.50 with total of ETB 1,972.00. Your current balance is ETB 4.96. Thanks for Banking with CBE. https://mbreciept.cbe.com.et/v2-Tok3  for feedback";

    @Test
    public void telebirrSendIncludesFees() {
        SmsParser.Parsed p = SmsParser.parse("127", SEND);
        assertNotNull(p);
        assertEquals(false, p.income);
        assertEquals(16.00, p.amount, 0.001);
        assertEquals("DKN5AB1C01", p.reference);
        assertEquals("Kedir Hussen", p.counterparty);
        assertEquals(1159.43, p.balanceAfter, 0.001);
        assertEquals(java.time.ZonedDateTime.of(2026, 11, 23, 18, 46, 37, 0, java.time.ZoneId.of("Africa/Addis_Ababa")).toInstant().toEpochMilli(), p.occurredAt);
    }

    @Test
    public void telebirrCashInIsIncome() {
        SmsParser.Parsed p = SmsParser.parse("127", CASH_IN);
        assertNotNull(p);
        assertEquals(true, p.income);
        assertEquals(9706.00, p.amount, 0.001);
        assertEquals("DKO6AB9C09", p.reference);
    }

    @Test
    public void telebirrWalletToBank() {
        SmsParser.Parsed p = SmsParser.parse("127", BANK);
        assertNotNull(p);
        assertEquals(4509.00, p.amount, 0.001);
        assertEquals("DKO7AC0C10", p.reference);
        assertEquals("Awash International Bank S C", p.counterparty);
    }

    @Test
    public void cbeReceivedTransferAndDebit() {
        SmsParser.Parsed in = SmsParser.parse("CBE", CBE_IN);
        assertNotNull(in);
        assertEquals(true, in.income);
        assertEquals(5000.00, in.amount, 0.001);
        assertEquals("Biniam Mulugeta", in.counterparty);
        assertEquals("v2-Tok1", in.reference);

        SmsParser.Parsed out = SmsParser.parse("CBE", CBE_OUT);
        assertNotNull(out);
        assertEquals(3481.20, out.amount, 0.001); // 3,480.00 plus charge, VAT and levy

        SmsParser.Parsed debit = SmsParser.parse("CBE", CBE_DEBIT);
        assertNotNull(debit);
        assertEquals(1972.00, debit.amount, 0.001);
        assertEquals(4.96, debit.balanceAfter, 0.001);
    }

    @Test
    public void unknownMessagesAreIgnoredNotGuessed() {
        assertNull(SmsParser.parse("Awash", "Your account has been debited with ETB 500.00"));
        assertNull(SmsParser.parse("127", "Your OTP is 123456. Thank you for using telebirr"));
        assertNull(SmsParser.parse("MOM", "Send me ETB 200 for lunch"));
        assertNull(SmsParser.parse(null, null));
        // A genuine-looking bank message from a personal number is a forgery.
        assertNull(SmsParser.parse("+251911000000", CASH_IN));
        assertNull(SmsParser.parse("MOM", CBE_IN));
    }

    @Test
    public void newerCbeWordingIsRead() {
        SmsParser.Parsed sent = SmsParser.parse("CBE", "Dear Abebe, You have transfered ETB 30.00 to Selam Tesfaye on 22/12/2025 at 13:38:29 from your account 1*********8503. Your account has been debited with a S.charge of ETB 0.50 and 15% VAT of ETB0.08, with a total of ETB 30.58. Your Current Balance is ETB 27.67. Thank you for Banking with CBE! https://apps.cbe.com.et:100/?id=FT25356ABCD1234567 For feedback click the link https://forms.gle/x");
        assertNotNull(sent);
        assertEquals(false, sent.income);
        assertEquals(30.58, sent.amount, 0.001);
        assertEquals("FT25356ABCD1234567", sent.reference);
        assertEquals("Selam Tesfaye", sent.counterparty);
        assertEquals(27.67, sent.balanceAfter, 0.001);

        SmsParser.Parsed wholeBirr = SmsParser.parse("CBE", "Dear Abebe your Account 1*********8503 has been credited with ETB 10. Your Current Balance is ETB 37.67. Thank you for Banking with CBE! https://apps.cbe.com.et:100/BranchReceipt/FT25356XYZ1&123456");
        assertNotNull(wholeBirr);
        assertEquals(true, wholeBirr.income);
        assertEquals(10.0, wholeBirr.amount, 0.001);
        assertEquals("FT25356XYZ1", wholeBirr.reference);

        SmsParser.Parsed debit = SmsParser.parse("CBE", "Dear Abebe your Account 1*********8503 has been debited with ETB 5.00. Your Current Balance is ETB 32.67 Thank you for Banking with CBE! https://apps.cbe.com.et:100/?id=FT25357WMG6R123456");
        assertNotNull(debit);
        assertEquals(false, debit.income);
        assertEquals(5.0, debit.amount, 0.001);

        SmsParser.Parsed in = SmsParser.parse("CBE", "Dear Abebe your Account 1*********8503 has been Credited with ETB 21,000.00 from Selam Tesfaye, on 23/12/2025 at 12:28:45 with Ref No FT25357QBPFV Your Current Balance is ETB 21,032.67. Thank you for Banking with CBE! https://apps.cbe.com.et:100/?id=FT25357QBPFV123456");
        assertNotNull(in);
        assertEquals(true, in.income);
        assertEquals(21000.0, in.amount, 0.001);
        assertEquals("Selam Tesfaye", in.counterparty);
        assertEquals("FT25357QBPFV", in.reference);
    }

    @Test
    public void otherBanksAreReadOnlyWhenTheDirectionIsClear() {
        SmsParser.Parsed p = SmsParser.parse("Awash Bank", "Your account 0132*** has been debited with ETB 250.00 on 12/10/2026. Ref: AWB1234567. Your balance is ETB 1,200.00");
        assertNotNull(p);
        assertEquals("Awash Bank (auto)", p.source);
        assertEquals(false, p.income);
        assertEquals(250.0, p.amount, 0.001);
        assertEquals("AWB1234567", p.reference);
        assertNull(SmsParser.parse("Awash Bank", "ETB 250 was debited and ETB 100 credited"));
        assertNull(SmsParser.parse("Awash Bank", "Dear customer, open an account today and win ETB 1000"));
        assertNull(SmsParser.parse("SomeShop", "Your account has been debited with ETB 250.00"));
    }
}
