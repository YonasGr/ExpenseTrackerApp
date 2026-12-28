package com.expensetracker.auth;

import android.os.Bundle;
import android.net.Uri;
import com.expensetracker.onboarding.SetupPrefs;
import com.google.android.material.button.MaterialButton;
import com.expensetracker.ui.Motion;
import android.view.animation.OvershootInterpolator;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.ViewGroup;
import android.animation.ValueAnimator;
import android.animation.ObjectAnimator;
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
        showGoogleMark();
        if (new SetupPrefs(this).hasPending()) {
            findViewById(R.id.tv_plan_ready).setVisibility(View.VISIBLE);
        }
        if (Motion.enabled()) {
            playEntrance();
        }
    }

    private static final int[] BENEFITS = {
            R.string.auth_benefit_sms, R.string.auth_benefit_budget, R.string.auth_benefit_goal};
    private final java.util.List<ObjectAnimator> floating = new java.util.ArrayList<>();
    private int benefit;

    private final Runnable nextBenefit = new Runnable() {
        @Override
        public void run() {
            TextView line = findViewById(R.id.auth_benefit);
            line.animate().alpha(0f).translationY(-12f).setDuration(220).withEndAction(() -> {
                benefit = (benefit + 1) % BENEFITS.length;
                line.setText(BENEFITS[benefit]);
                line.setTranslationY(12f);
                line.animate().alpha(1f).translationY(0f).setDuration(280).start();
            }).start();
            line.postDelayed(this, 3000);
        }
    };

    /** The official mark ships inside Google's own library, so it is used as supplied. */
    private void showGoogleMark() {
        int mark = getResources().getIdentifier(
                "googleg_standard_color_18", "drawable", getPackageName());
        if (mark != 0) {
            MaterialButton google = (MaterialButton) button;
            google.setIconTint(null);
            google.setIcon(ContextCompat.getDrawable(this, mark));
        }
    }

    /** Logo pops in, the icons burst out around it and then drift, the rest rises into place. */
    private void playEntrance() {
        float dp = getResources().getDisplayMetrics().density;
        View logo = findViewById(R.id.auth_logo);
        logo.setScaleX(0.4f);
        logo.setScaleY(0.4f);
        logo.setAlpha(0f);
        logo.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(600)
                .setInterpolator(new OvershootInterpolator(2f)).start();
        ViewGroup hero = findViewById(R.id.auth_hero);
        int order = 0;
        for (int i = 0; i < hero.getChildCount(); i++) {
            View icon = hero.getChildAt(i);
            if (!"float".equals(icon.getTag())) {
                continue;
            }
            icon.setScaleX(0f);
            icon.setScaleY(0f);
            icon.animate().scaleX(1f).scaleY(1f).setStartDelay(250 + order * 90L)
                    .setDuration(450).setInterpolator(new OvershootInterpolator()).start();
            ObjectAnimator drift = ObjectAnimator.ofFloat(icon, View.TRANSLATION_Y,
                    -7 * dp, 7 * dp);
            drift.setDuration(1800 + order * 230L);
            drift.setRepeatCount(ValueAnimator.INFINITE);
            drift.setRepeatMode(ValueAnimator.REVERSE);
            drift.setInterpolator(new AccelerateDecelerateInterpolator());
            drift.start();
            floating.add(drift);
            order++;
        }
        ViewGroup content = findViewById(R.id.auth_content);
        for (int i = 1; i < content.getChildCount(); i++) {
            View item = content.getChildAt(i);
            item.setAlpha(0f);
            item.setTranslationY(28 * dp);
            item.animate().alpha(1f).translationY(0f).setStartDelay(350 + i * 90L)
                    .setDuration(420).start();
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        for (ObjectAnimator drift : floating) {
            drift.resume();
        }
        findViewById(R.id.auth_benefit).postDelayed(nextBenefit, 3000);
    }

    @Override
    protected void onStop() {
        findViewById(R.id.auth_benefit).removeCallbacks(nextBenefit);
        for (ObjectAnimator drift : floating) {
            drift.pause();
        }
        super.onStop();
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
                            GoogleIdTokenCredential google = GoogleIdTokenCredential.createFrom(
                                    ((CustomCredential) credential).getData());
                            finishSignIn(google.getIdToken(), nonce, google.getProfilePictureUri());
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

    private void finishSignIn(String idToken, String nonce, Uri profilePictureUri) {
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
                ProfilePhotoStore.saveGooglePhoto(app, profilePictureUri);
                AppPinLockState.unlock();
                boolean isNew = created;
                runOnUiThread(() -> LoadingButton.finish(this, button, progress, () -> {
                    SetupPrefs setup = new SetupPrefs(this);
                    if (!isNew) {
                        setup.clearPending(); // never overwrite an existing person's budgets
                    } else if (!setup.hasPending()) {
                        setup.markSetupDone(userIdNow());
                    }
                    startActivity(new android.content.Intent(
                            this, com.expensetracker.onboarding.PermissionsActivity.class)
                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK
                                    | android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK));
                }));
            } catch (Exception e) {
                Log.w("LoginActivity", "Could not finish sign-in", e);
                runOnUiThread(() -> fail(R.string.google_failed));
            }
        });
    }

    private long userIdNow() {
        return ExpensetrackerApp.from(this).getSessionManager().getUserId();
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
