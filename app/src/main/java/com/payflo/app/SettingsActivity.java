package com.payflo.app;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

public class SettingsActivity extends AppCompatActivity {
    private PayFloStore store;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new PayFloStore(this);
        setContentView(R.layout.activity_settings);

        LinearLayout card = findViewById(R.id.cardSettings);
        card.setBackgroundResource(store.isFancyMode() ? R.drawable.bg_glass_fancy : R.drawable.bg_card_plain);

        Button btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());

        findViewById(R.id.btnToggleTheme).setOnClickListener(v -> {
            boolean next = !store.isDarkMode();
            store.setDarkMode(next);
            AppCompatDelegate.setDefaultNightMode(
                    next ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
            recreate();
        });

        findViewById(R.id.btnToggleFancy).setOnClickListener(v -> {
            boolean next = !store.isFancyMode();
            store.setFancyMode(next);
            card.setBackgroundResource(next ? R.drawable.bg_glass_fancy : R.drawable.bg_card_plain);
            Toast.makeText(this, next ? "Fancy Mode ON" : "Plain Mode ON", Toast.LENGTH_SHORT).show();
        });

        EditText etBudget = findViewById(R.id.etBudgetLimit);
        etBudget.setText(String.valueOf((int) store.getBudgetLimit()));
        findViewById(R.id.btnSaveBudget).setOnClickListener(v -> {
            try {
                double val = Double.parseDouble(etBudget.getText().toString().trim());
                if (val > 0) {
                    store.setBudgetLimit(val);
                    Toast.makeText(this, "Budget saved", Toast.LENGTH_SHORT).show();
                }
            } catch (Exception e) {
                Toast.makeText(this, "Enter valid number", Toast.LENGTH_SHORT).show();
            }
        });

        EditText etNewPwd = findViewById(R.id.etNewPassword);
        findViewById(R.id.btnUpdatePassword).setOnClickListener(v -> {
            String p = etNewPwd.getText().toString().trim();
            if (p.length() >= 4) {
                store.setPassword(p);
                etNewPwd.setText("");
                Toast.makeText(this, "Personal password updated", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Minimum 4 characters", Toast.LENGTH_SHORT).show();
            }
        });
    }
}