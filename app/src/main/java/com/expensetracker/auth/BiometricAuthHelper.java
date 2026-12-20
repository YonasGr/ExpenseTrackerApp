package com.expensetracker.auth;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.hardware.biometrics.BiometricManager;
import android.hardware.biometrics.BiometricPrompt;
import android.os.Build;
import android.os.CancellationSignal;
import android.provider.Settings;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.core.content.ContextCompat;

/**
 * Hardware-backed biometric helper using platform {@link BiometricPrompt} (API 28+) with graceful
 * capability detection and cancellation support.
 */
public final class BiometricAuthHelper {

    public enum Status {
        READY,
        NOT_ENROLLED,
        UNAVAILABLE
    }

    public interface Callback {
        void onSuccess();
        void onError(@Nullable CharSequence message);
        void onCancelled();
    }

    private BiometricAuthHelper() {
    }

    @NonNull
    public static Status status(@NonNull Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return Status.UNAVAILABLE;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            BiometricManager manager = context.getSystemService(BiometricManager.class);
            if (manager == null) {
                return Status.UNAVAILABLE;
            }
            int result = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                    ? manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG
                            | BiometricManager.Authenticators.BIOMETRIC_WEAK)
                    : manager.canAuthenticate();
            if (result == BiometricManager.BIOMETRIC_SUCCESS) {
                return Status.READY;
            }
            if (result == BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED) {
                return Status.NOT_ENROLLED;
            }
            return Status.UNAVAILABLE;
        }
        PackageManager pm = context.getPackageManager();
        return pm != null && pm.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
                ? Status.READY
                : Status.UNAVAILABLE;
    }

    public static boolean canAuthenticate(@NonNull Context context) {
        return status(context) == Status.READY;
    }

    @Nullable
    public static CancellationSignal authenticate(@NonNull Context context,
            @NonNull CharSequence title,
            @NonNull CharSequence subtitle,
            @NonNull CharSequence negativeText,
            @NonNull Callback callback) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P || !canAuthenticate(context)) {
            callback.onError(null);
            return null;
        }
        return authenticateApi28(context, title, subtitle, negativeText, callback);
    }

    @RequiresApi(api = Build.VERSION_CODES.P)
    private static CancellationSignal authenticateApi28(@NonNull Context context,
            @NonNull CharSequence title,
            @NonNull CharSequence subtitle,
            @NonNull CharSequence negativeText,
            @NonNull Callback callback) {
        CancellationSignal signal = new CancellationSignal();
        BiometricPrompt.Builder builder = new BiometricPrompt.Builder(context)
                .setTitle(title)
                .setSubtitle(subtitle)
                .setNegativeButton(negativeText, ContextCompat.getMainExecutor(context),
                        (dialog, which) -> callback.onCancelled());
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            builder.setConfirmationRequired(false);
        }
        BiometricPrompt prompt = builder.build();
        prompt.authenticate(signal, ContextCompat.getMainExecutor(context),
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(
                            BiometricPrompt.AuthenticationResult result) {
                        callback.onSuccess();
                    }

                    @Override
                    public void onAuthenticationError(int errorCode, CharSequence errString) {
                        if (errorCode == BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED
                                || errorCode == BiometricPrompt.BIOMETRIC_ERROR_CANCELED) {
                            callback.onCancelled();
                        } else {
                            callback.onError(errString);
                        }
                    }
                });
        return signal;
    }

    @NonNull
    public static Intent enrollIntent() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return new Intent(Settings.ACTION_BIOMETRIC_ENROLL);
        }
        return new Intent(Settings.ACTION_SECURITY_SETTINGS);
    }
}
