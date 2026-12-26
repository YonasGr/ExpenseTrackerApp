# Release shrinking is on. Add keep rules here if a release build fails where debug works.

-if class androidx.credentials.CredentialManager
-keep class androidx.credentials.playservices.** { *; }
