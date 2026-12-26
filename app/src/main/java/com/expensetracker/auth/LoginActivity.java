package com.expensetracker.auth;

import android.os.Bundle;
import android.os.CancellationSignal;
import android.util.Log;
import android.view.View;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;

import com.expensetracker.BuildConfig;
import com.expensetracker.ExpensetrackerApp;
import com.expensetracker.R;
import com.expensetracker.data.AppDatabase;
import com.expensetracker.data.entity.User;
import com.expensetracker.ui.BaseActivity;
import com.expensetracker.ui.LoadingButton;
import com.expensetracker.ui.Navigator;
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.UUID;

/** One button for signing in and signing up. */
public class LoginActivity extends BaseActivity {

    private View button;
    private View progress;
    private TextView error;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        button = findViewById(R.id.btn_sign_in);
        progress = findViewById(R.id.progress);
        error = findViewById(R.id.tv_error);
        button.setOnClickListener(v -> start());
    }

    private void start() {
        error.setVisibility(View.GONE);
        if (!SupabaseAuth.configured()) {
            fail(R.string.google_not_configured);
            return;
        }
        LoadingButton.show(button, progress, true);
        // Google gets the hash and Supabase gets the original, so a token cannot be replayed.
        String nonce = UUID.randomUUID().toString();
        GetCredentialRequest request = new GetCredentialRequest.Builder()
                .addCredentialOption(new GetSignInWithGoogleOption.Builder(
                        BuildConfig.GOOGLE_WEB_CLIENT_ID).setNonce(sha256(nonce)).build())
                .build();
        CredentialManager.create(this).getCredentialAsync(this, request, new CancellationSignal(),
                ContextCompat.getMainExecutor(this),
                new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                    @Override
                    public void onResult(GetCredentialResponse response) {
                        Credential credential = response.getCredential();
                        if (credential instanceof CustomCredential
                                && GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                                .equals(credential.getType())) {
                            finishSignIn(GoogleIdTokenCredential.createFrom(
                                    ((CustomCredential) credential).getData()).getIdToken(), nonce);
                        } else {
                            fail(R.string.google_failed);
                        }
                    }

                    @Override
                    public void onError(GetCredentialException e) {
                        Log.w("LoginActivity", "Google sign-in failed", e);
                        if (e instanceof GetCredentialCancellationException) {
                            LoadingButton.show(button, progress, false);
                        } else {
                            fail(R.string.google_failed);
                        }
                    }
                });
    }

    private void finishSignIn(String idToken, String nonce) {
        ExpensetrackerApp app = ExpensetrackerApp.from(this);
        app.getIoExecutor().execute(() -> {
            try {
                SupabaseAuth.Account account = SupabaseAuth.signIn(idToken, nonce);
                AppDatabase db = AppDatabase.getInstance(app);
                SessionManager session = app.getSessionManager();
                User user = db.userDao().findByEmail(account.email);
                long userId;
                boolean created = false;
                if (user != null) {
                    userId = user.id;
                } else if (session.isLocal()) {
                    // A PIN-only account becomes this Google account and keeps its records.
                    userId = session.getUserId();
                    db.userDao().updateProfile(userId, account.name, account.email);
                } else {
                    AuthResult result = app.getRepository().register(
                            account.name, account.email, UUID.randomUUID().toString());
                    if (!result.isOk()) {
                        throw new IllegalStateException("Could not create the account");
                    }
                    userId = result.getUserId();
                    created = true;
                }
                if (session.takePinReset(userId)) {
                    AppPinCredentialStore.clear(app, userId);
                }
                session.signIn(userId);
                session.markLocal(-1);
                AppPinLockState.unlock();
                boolean isNew = created;
                runOnUiThread(() -> LoadingButton.finish(this, button, progress, () -> {
                    if (isNew) {
                        Navigator.openSetup(this);
                    } else {
                        Navigator.openDashboard(this);
                    }
                }));
            } catch (Exception e) {
                Log.w("LoginActivity", "Could not finish sign-in", e);
                runOnUiThread(() -> fail(R.string.google_failed));
            }
        });
    }

    private void fail(int message) {
        LoadingButton.show(button, progress, false);
        error.setText(message);
        error.setVisibility(View.VISIBLE);
    }

    private static String sha256(String value) {
        try {
            StringBuilder hex = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8))) {
                hex.append(String.format(java.util.Locale.ROOT, "%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
