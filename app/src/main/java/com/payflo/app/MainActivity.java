package com.payflo.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CalendarView;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationView;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {
    private PayFloStore store;
    private DrawerLayout drawerLayout;
    private LinearLayout pageDashboard, pageCalendar, pageExpenses;
    private TextView tvTopHeader, tvNetBalance, tvSalaryTotal, tvExpenseTotal, tvBudgetHealth;
    private TextView tvDashEmiPreview, tvDashRecentPreview, tvSelectedDate, tvEmiRecords, tvLedgerList;
    private CalendarView calendarView;
    private Button btnToggleCalendar;
    private EditText etTitle, etAmount, etEmiTitle, etEmiAmount;
    private String selectedDateStr;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new PayFloStore(this);
        setContentView(R.layout.activity_main);

        drawerLayout = findViewById(R.id.drawerLayout);
        tvTopHeader = findViewById(R.id.tvTopHeader);
        pageDashboard = findViewById(R.id.pageDashboard);
        pageCalendar = findViewById(R.id.pageCalendar);
        pageExpenses = findViewById(R.id.pageExpenses);

        tvNetBalance = findViewById(R.id.tvNetBalance);
        tvSalaryTotal = findViewById(R.id.tvSalaryTotal);
        tvExpenseTotal = findViewById(R.id.tvExpenseTotal);
        tvBudgetHealth = findViewById(R.id.tvBudgetHealth);
        tvDashEmiPreview = findViewById(R.id.tvDashEmiPreview);
        tvDashRecentPreview = findViewById(R.id.tvDashRecentPreview);

        calendarView = findViewById(R.id.calendarView);
        btnToggleCalendar = findViewById(R.id.btnToggleCalendar);
        tvSelectedDate = findViewById(R.id.tvSelectedDate);
        tvEmiRecords = findViewById(R.id.tvEmiRecords);
        etEmiTitle = findViewById(R.id.etEmiTitle);
        etEmiAmount = findViewById(R.id.etEmiAmount);

        etTitle = findViewById(R.id.etTitle);
        etAmount = findViewById(R.id.etAmount);
        tvLedgerList = findViewById(R.id.tvLedgerList);

        selectedDateStr = store.todayString();
        tvSelectedDate.setText("Selected Date: " + selectedDateStr);

        findViewById(R.id.btnOpenDrawer).setOnClickListener(v ->
                drawerLayout.openDrawer(GravityCompat.START));

        NavigationView navView = findViewById(R.id.navigationView);
        navView.setNavigationItemSelectedListener(item -> {
            drawerLayout.closeDrawer(GravityCompat.START);
            int id = item.getItemId();
            if (id == R.id.drawer_records_hub || id == R.id.drawer_import_stmt) {
                startActivity(new Intent(this, RecordsHubActivity.class));
            } else if (id == R.id.drawer_settings) {
                startActivity(new Intent(this, SettingsActivity.class));
            }
            return true;
        });

        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_dashboard) {
                switchPage(1);
                return true;
            } else if (id == R.id.nav_calendar) {
                switchPage(2);
                return true;
            } else if (id == R.id.nav_expenses) {
                switchPage(3);
                return true;
            }
            return false;
        });

        calendarView.setOnDateChangeListener((view, year, month, dayOfMonth) -> {
            selectedDateStr = String.format(Locale.US, "%02d/%02d/%04d", dayOfMonth, (month + 1), year);
            tvSelectedDate.setText("Selected Date: " + selectedDateStr);
        });

        btnToggleCalendar.setOnClickListener(v -> {
            boolean next = !store.isCalendarVisible();
            store.setCalendarVisible(next);
            applyCalendarVisibility();
        });

        findViewById(R.id.btnAddEmi).setOnClickListener(v -> {
            String title = etEmiTitle.getText().toString().trim();
            String amtStr = etEmiAmount.getText().toString().trim();
            if (title.isEmpty() || amtStr.isEmpty()) {
                Toast.makeText(this, "Enter EMI name and amount", Toast.LENGTH_SHORT).show();
                return;
            }
            try {
                double amt = Double.parseDouble(amtStr);
                if (amt <= 0) return;
                store.addEmiRecord(title, amt, selectedDateStr);
                etEmiTitle.setText("");
                etEmiAmount.setText("");
                refreshAll();
                Toast.makeText(this, "EMI saved to calendar", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, "Invalid amount", Toast.LENGTH_SHORT).show();
            }
        });

        findViewById(R.id.btnAddExpense).setOnClickListener(v -> addEntry(false));
        findViewById(R.id.btnAddIncome).setOnClickListener(v -> addEntry(true));
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyCardStyle();
        applyCalendarVisibility();
        refreshAll();
    }

    private void switchPage(int page) {
        pageDashboard.setVisibility(page == 1 ? View.VISIBLE : View.GONE);
        pageCalendar.setVisibility(page == 2 ? View.VISIBLE : View.GONE);
        pageExpenses.setVisibility(page == 3 ? View.VISIBLE : View.GONE);
        if (page == 1) tvTopHeader.setText("âœ¦ PayFlo Dashboard");
        if (page == 2) tvTopHeader.setText("âœ¦ EMI & Schedule Calendar");
        if (page == 3) tvTopHeader.setText("âœ¦ Expenses & Salary Ledger");
    }

    private void applyCalendarVisibility() {
        boolean vis = store.isCalendarVisible();
        calendarView.setVisibility(vis ? View.VISIBLE : View.GONE);
        btnToggleCalendar.setText(vis ? "Hide Calendar" : "Show Calendar");
    }

    private void applyCardStyle() {
        int bg = store.isFancyMode() ? R.drawable.bg_glass_fancy : R.drawable.bg_card_plain;
        int[] cardIds = {
            R.id.cardDashHero, R.id.cardDashUpcoming, R.id.cardDashRecent,
            R.id.cardCalControl, R.id.cardEmiList, R.id.cardAddLedger, R.id.cardFullLedger
        };
        for (int id : cardIds) {
            ((LinearLayout) findViewById(id)).setBackgroundResource(bg);
        }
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
            refreshAll();
            Toast.makeText(this, isIncome ? "Salary/Income added" : "Expense added", Toast.LENGTH_SHORT).show();
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Invalid amount", Toast.LENGTH_SHORT).show();
        }
    }

    private void refreshAll() {
        double inc = store.getTotalIncome();
        double exp = store.getTotalExpense();
        double net = inc - exp;
        double limit = store.getBudgetLimit();

        tvNetBalance.setText(String.format(Locale.US, "â‚¹ %.2f", net));
        tvSalaryTotal.setText(String.format(Locale.US, "Total Salary / Income: â‚¹ %.2f", inc));
        tvExpenseTotal.setText(String.format(Locale.US, "Total Expenses: â‚¹ %.2f", exp));
        tvBudgetHealth.setText(String.format(Locale.US, "Monthly Budget Usage: â‚¹ %.0f / â‚¹ %.0f", exp, limit));

        int colorRes = exp > limit ? R.color.status_bad : (exp > limit * 0.8 ? R.color.status_warn : R.color.status_good);
        tvBudgetHealth.setTextColor(ContextCompat.getColor(this, colorRes));

        tvDashEmiPreview.setText(store.getFormattedEmis(4));
        tvDashRecentPreview.setText(store.getFormattedLedger(4));
        tvEmiRecords.setText(store.getFormattedEmis(30));
        tvLedgerList.setText(store.getFormattedLedger(50));
    }
}