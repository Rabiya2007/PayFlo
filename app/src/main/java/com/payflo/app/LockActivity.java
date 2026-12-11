package com.payflo.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

public class LockActivity extends AppCompatActivity {
    private PayFloStore store;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        store = new PayFloStore(this);
        AppCompatDelegate.setDefaultNightMode(
                store.isDarkMode() ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lock);

        LinearLayout lockCard = findViewById(R.id.lockCard);
        lockCard.setBackgroundResource(store.isFancyMode() ? R.drawable.bg_glass_fancy : R.drawable.bg_card_plain);

        TextView tvTitle = findViewById(R.id.tvLockTitle);
        TextView tvSub = findViewById(R.id.tvLockSubtitle);
        EditText etPwd = findViewById(R.id.etPassword);
        EditText etConfirm = findViewById(R.id.etConfirmPassword);
        Button btnUnlock = findViewById(R.id.btnUnlock);
        Button btnBio = findViewById(R.id.btnBiometric);

        boolean existing = store.hasPassword();
        if (existing) {
            tvTitle.setText("Unlock PayFlo");
            tvSub.setText("Enter your vault password or verify via biometric sensor");
            etConfirm.setVisibility(View.GONE);
            btnUnlock.setText("Unlock Vault");

            if (BiometricManager.from(this).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK)
                    == BiometricManager.BIOMETRIC_SUCCESS) {
                btnBio.setVisibility(View.VISIBLE);
                btnBio.setOnClickListener(v -> triggerBiometric());
                triggerBiometric();
            }
        }

        btnUnlock.setOnClickListener(v -> {
            String p1 = etPwd.getText().toString().trim();
            if (p1.length() < 4) {
                Toast.makeText(this, "Enter at least 4 characters", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!existing) {
                String p2 = etConfirm.getText().toString().trim();
                if (!p1.equals(p2)) {
                    Toast.makeText(this, "Passwords do not match", Toast.LENGTH_SHORT).show();
                    return;
                }
                store.setPassword(p1);
                openDashboard();
            } else {
                if (store.verifyPassword(p1)) {
                    openDashboard();
                } else {
                    Toast.makeText(this, "Incorrect password", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void triggerBiometric() {
        BiometricPrompt prompt = new BiometricPrompt(this,
                ContextCompat.getMainExecutor(this),
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                        openDashboard();
                    }
                });
        BiometricPrompt.PromptInfo info = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("PayFlo Biometric Security")
                .setSubtitle("Authenticate to open your offline finance vault")
                .setNegativeButtonText("Use Password")
                .build();
        prompt.authenticate(info);
    }

    private void openDashboard() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}