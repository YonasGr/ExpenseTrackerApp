package com.expensetracker.auth;

import com.expensetracker.BuildConfig;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

/** Has Supabase verify a Google ID token. A first sign-in creates the Supabase user. */
final class SupabaseAuth {

    static final class Account {
        final String email;
        final String name;

        Account(String email, String name) {
            this.email = email;
            this.name = name;
        }
    }

    private SupabaseAuth() {
    }

    static boolean configured() {
        return !BuildConfig.SUPABASE_URL.isEmpty() && !BuildConfig.SUPABASE_ANON_KEY.isEmpty()
                && !BuildConfig.GOOGLE_WEB_CLIENT_ID.isEmpty();
    }

    /** Blocking; call off the main thread. */
    static Account signIn(String idToken, String rawNonce) throws IOException, JSONException {
        HttpURLConnection http = (HttpURLConnection) new URL(
                BuildConfig.SUPABASE_URL + "/auth/v1/token?grant_type=id_token").openConnection();
        try {
            http.setConnectTimeout(15000);
            http.setReadTimeout(15000);
            http.setDoOutput(true);
            http.setRequestProperty("apikey", BuildConfig.SUPABASE_ANON_KEY);
            http.setRequestProperty("Content-Type", "application/json");
            String body = new JSONObject().put("provider", "google")
                    .put("id_token", idToken).put("nonce", rawNonce).toString();
            try (OutputStream out = http.getOutputStream()) {
                out.write(body.getBytes(StandardCharsets.UTF_8));
            }
            if (http.getResponseCode() != 200) {
                throw new IOException("Supabase refused the sign-in: " + http.getResponseCode());
            }
            try (InputStream in = http.getInputStream();
                 Scanner text = new Scanner(in, "UTF-8").useDelimiter("\\A")) {
                JSONObject user = new JSONObject(text.next()).getJSONObject("user");
                String email = user.getString("email").toLowerCase(java.util.Locale.ROOT);
                JSONObject meta = user.optJSONObject("user_metadata");
                String name = meta == null ? "" : meta.optString("full_name");
                return new Account(email, name.isEmpty() ? email.split("@")[0] : name);
            }
        } finally {
            http.disconnect();
        }
    }
}
