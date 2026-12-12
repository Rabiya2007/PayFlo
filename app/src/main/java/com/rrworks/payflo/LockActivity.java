package com.rrworks.payflo;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.core.os.LocaleListCompat;
import java.util.concurrent.Executor;

public class LockActivity extends AppCompatActivity {

    private PayFloPrefs prefs;
    private EditText etPwd, etConfirm;
    private TextView tvSub;
    private Button btnUnlock, btnBio;
    private FrameLayout spinOverlay, spinCard;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        prefs = new PayFloPrefs(this);
        applySavedLocale();
        setTheme(prefs.isDark() ? R.style.Theme_PayFlo_Dark : R.style.Theme_PayFlo_Light);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lock);

        etPwd = findViewById(R.id.etPassword);
        etConfirm = findViewById(R.id.etConfirmPassword);
        tvSub = findViewById(R.id.tvVaultSub);
        btnUnlock = findViewById(R.id.btnUnlock);
        btnBio = findViewById(R.id.btnBiometric);
        spinOverlay = findViewById(R.id.spinCardOverlay);
        spinCard = findViewById(R.id.spinningCardContainer);

        findViewById(R.id.btnLangEn).setOnClickListener(v -> switchLanguage("en"));
        findViewById(R.id.btnLangKn).setOnClickListener(v -> switchLanguage("kn"));
        findViewById(R.id.btnLangHi).setOnClickListener(v -> switchLanguage("hi"));

        if (!prefs.hasPassword()) {
            tvSub.setText(R.string.vault_sub_create);
            etConfirm.setVisibility(View.VISIBLE);
            btnUnlock.setText(R.string.btn_create_enter);
            btnBio.setVisibility(View.GONE);
        }

        btnUnlock.setOnClickListener(v -> handlePasswordAction());
        btnBio.setOnClickListener(v -> triggerBiometric());
    }

    private void applySavedLocale() {
        LocaleListCompat locales = LocaleListCompat.forLanguageTags(prefs.getLang());
        AppCompatDelegate.setApplicationLocales(locales);
    }

    private void switchLanguage(String code) {
        prefs.setLang(code);
        applySavedLocale();
        recreate();
    }

    private void handlePasswordAction() {
        String p1 = etPwd.getText().toString().trim();
        if (p1.length() < 4) {
            Toast.makeText(this, "Enter at least 4 characters", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!prefs.hasPassword()) {
            String p2 = etConfirm.getText().toString().trim();
            if (!p1.equals(p2)) {
                Toast.makeText(this, "Passwords do not match", Toast.LENGTH_SHORT).show();
                return;
            }
            prefs.setPassword(p1);
            playOneTimeSpinAndOpenHome();
        } else if (prefs.checkPassword(p1)) {
            playOneTimeSpinAndOpenHome();
        } else {
            Toast.makeText(this, "Incorrect password", Toast.LENGTH_SHORT).show();
        }
    }

    private void triggerBiometric() {
        Executor executor = ContextCompat.getMainExecutor(this);
        BiometricPrompt prompt = new BiometricPrompt(this, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
                playOneTimeSpinAndOpenHome();
            }
        });
        BiometricPrompt.PromptInfo info = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.vault_title))
                .setSubtitle(getString(R.string.btn_biometric))
                .setNegativeButtonText("Cancel")
                .build();
        prompt.authenticate(info);
    }

    // Plays ONCE strictly between unlock and Home screen, then finishes LockActivity so it never reappears inside the app
    private void playOneTimeSpinAndOpenHome() {
        spinOverlay.setVisibility(View.VISIBLE);
        ObjectAnimator spin = ObjectAnimator.ofFloat(spinCard, "rotationY", 0f, 360f);
        spin.setDuration(950);
        spin.setInterpolator(new AccelerateDecelerateInterpolator());
        spin.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                Intent intent = new Intent(LockActivity.this, MainActivity.class);
                startActivity(intent);
                finish();
            }
        });
        spin.start();
    }
}