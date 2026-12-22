# 11. Bank message sync (telebirr, CBE and other banks)

Status: first release. Distributed as an APK, not through Google Play (Play restricts SMS access and
needs a separate approval for "SMS-based money management").

## Goal
Read transaction texts from Ethiopian banks and wallets on the phone and add them as entries
automatically, with no typing and no upload of any message.

## How it works
| Part | File | Job |
|---|---|---|
| Parser | `sms/SmsParser.java` | Recognises known message shapes and returns amount (fees and VAT included), direction, counterparty, reference, time and balance. Unknown messages return `null`; they are never guessed. Pure Java, covered by `SmsParserTest`. |
| Live reader | `sms/SmsReceiver.java` | Handles `SMS_RECEIVED` while the app is closed, parses, and saves. |
| Past messages | `sms/SmsImporter.java` | Imports the last 12 months on demand and returns a `Report` (counts, reason for any failure, samples of unrecognised texts with long numbers hidden). |
| Catch-up | `SmsImporter.catchUp` | Runs each time the app opens, from one day before the last sync. This keeps sync working on phones that stop background receivers. |
| Screen | `sms/SmsSyncActivity.java` | Opt-in switch, permission request, import button, and the diagnostics report. |
| Storage | `Repository.importSms` | Adds the entry under **Other** (creating it if missing). |

## Data
`transactions.smsRef` (schema version 3, migration `FROM_2_TO_3`) holds `source:reference`, or
`source:amount:time` when a message has no reference. An index on `(userId, smsRef)` makes the
duplicate check cheap. Importing the same message twice adds nothing.

## Supported messages
- telebirr: transfer to a person, transfer to a bank, cash in from an agent.
- CBE: received transfer, sent transfer, debit, plus the newer wording ("has been credited/debited with ETB ...", "You have transfered ETB ...", "Ref No FT..."), whose receipt link is on `apps.cbe.com.et`.
- Other banks and wallets (Awash, Dashen, BOA, Zemen, Nib, M-PESA, CBE Birr and the rest of the sender list in `SmsSenders`): a cautious generic reader. It needs a known sender, an ETB amount and clear evidence of one direction (debited/withdrawn/paid vs credited/deposited/received); ambiguous messages are ignored. Entries are labelled "<Bank> (auto)" so they can be checked, and fees are not added. Replace this with an exact template once real messages from that bank are collected.
- Not yet: exact templates for banks other than telebirr and CBE; telebirr airtime and bill payments.
  Add a case in `SmsParser` plus a test using a real redacted message. Never add a pattern from a guess.

## Privacy
Messages are read and parsed on the phone. Nothing is uploaded. Only the parsed amount, note and
reference are stored. The feature is off until the person turns it on and grants the permission.

## Known limits and risks
- Android 13+ blocks the SMS permission for sideloaded apps until "Allow restricted settings" is chosen.
- There is no sender allowlist, so a forged text with the right wording would be accepted.
- All automatic entries use **Other**; per-bank categories are future work.
- Banks change wording; update the parser and its tests when that happens.

## Troubleshooting
Open Profile, Bank message sync. The report under the switch shows what the last import or the last live
message did and why anything failed. If live messages never appear there, the phone is blocking
background receivers (check autostart and battery settings); the catch-up on app open still works.

## Tests
`SmsParserTest` (parser on real redacted telebirr and CBE texts, and on messages that must be ignored).
Manual: turn on, import, confirm entries and the report, re-import and confirm nothing is added twice,
send a real message and confirm it appears.

## Seeing the entries
The Transactions and Dashboard screens open on the current month. Imported entries keep the date of their
message, so older ones are in earlier months. The sync report states the date range that was imported.
