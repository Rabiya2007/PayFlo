package com.payflo.app;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends AppCompatActivity {
    private PayFloStore store;
    private TextView tvBalance, tvCashFlow, tvBudget, tvLedger;
    private EditText etTitle, etAmount;

    private final ActivityResultLauncher<String[]> statementPicker =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), this::importStatementUri);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new PayFloStore(this);
        setContentView(R.layout.activity_main);

        tvBalance = findViewById(R.id.tvNetBalance);
        tvCashFlow = findViewById(R.id.tvCashFlowSummary);
        tvBudget = findViewById(R.id.tvBudgetHealth);
        tvLedger = findViewById(R.id.tvLedgerList);
        etTitle = findViewById(R.id.etTitle);
        etAmount = findViewById(R.id.etAmount);

        findViewById(R.id.btnSettings).setOnClickListener(v ->
                startActivity(new Intent(this, SettingsActivity.class)));

        findViewById(R.id.btnAddExpense).setOnClickListener(v -> addEntry(false));
        findViewById(R.id.btnAddIncome).setOnClickListener(v -> addEntry(true));
        findViewById(R.id.btnUploadStatement).setOnClickListener(v ->
                statementPicker.launch(new String[]{"text/*", "application/pdf", "application/vnd.ms-excel"}));
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyCardStyle();
        refreshDashboard();
    }

    private void applyCardStyle() {
        int bg = store.isFancyMode() ? R.drawable.bg_glass_fancy : R.drawable.bg_card_plain;
        ((LinearLayout) findViewById(R.id.cardSummary)).setBackgroundResource(bg);
        ((LinearLayout) findViewById(R.id.cardActions)).setBackgroundResource(bg);
        ((LinearLayout) findViewById(R.id.cardLedger)).setBackgroundResource(bg);
    }

    private void addEntry(boolean isIncome) {
        String title = etTitle.getText().toString().trim();
        String amtStr = etAmount.getText().toString().trim();
        if (title.isEmpty() || amtStr.isEmpty()) {
            Toast.makeText(this, "Enter title and amount", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            double amt = Double.parseDouble(amtStr);
            if (amt <= 0) return;
            store.addTransaction(title, amt, isIncome, "Manual");
            etTitle.setText("");
            etAmount.setText("");
            refreshDashboard();
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Invalid amount", Toast.LENGTH_SHORT).show();
        }
    }

    private void importStatementUri(Uri uri) {
        if (uri == null) return;
        int imported = 0;
        try (InputStream is = getContentResolver().openInputStream(uri);
             BufferedReader br = new BufferedReader(new InputStreamReader(is))) {
            String line;
            Pattern numPat = Pattern.compile("([0-9]+\\.[0-9]{2})");
            while ((line = br.readLine()) != null) {
                String lower = line.toLowerCase(Locale.US);
                if (lower.contains("date") && lower.contains("amount")) continue;
                Matcher m = numPat.matcher(line.replace(",", ""));
                if (m.find()) {
                    double val = Double.parseDouble(m.group(1));
                    boolean isCr = lower.contains("cr") || lower.contains("credit") || lower.contains("salary");
                    String label = line.length() > 28 ? line.substring(0, 28).trim() : line.trim();
                    store.addTransaction(label, val, isCr, "Statement");
                    imported++;
                }
            }
            Toast.makeText(this, "Imported " + imported + " statement rows", Toast.LENGTH_LONG).show();
            refreshDashboard();
        } catch (Exception e) {
            Toast.makeText(this, "Could not read statement file", Toast.LENGTH_SHORT).show();
        }
    }

    private void refreshDashboard() {
        double inc = store.getTotalIncome();
        double exp = store.getTotalExpense();
        double net = inc - exp;
        double limit = store.getBudgetLimit();

        tvBalance.setText(String.format(Locale.US, "â‚¹ %.2f", net));
        tvCashFlow.setText(String.format(Locale.US, "Income: â‚¹ %.2f  |  Expenses: â‚¹ %.2f", inc, exp));
        tvBudget.setText(String.format(Locale.US, "Monthly Budget: â‚¹ %.0f / â‚¹ %.0f", exp, limit));

        int colorRes = exp > limit ? R.color.status_bad : (exp > limit * 0.8 ? R.color.status_warn : R.color.status_good);
        tvBudget.setTextColor(ContextCompat.getColor(this, colorRes));
        tvLedger.setText(store.getFormattedLedger());
    }
}