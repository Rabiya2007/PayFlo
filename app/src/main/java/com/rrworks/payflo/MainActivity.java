package com.rrworks.payflo;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.os.Bundle;
import android.os.Environment;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CalendarView;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.ContextCompat;
import androidx.core.os.LocaleListCompat;
import java.io.File;
import java.io.FileOutputStream;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private PayFloPrefs prefs;
    private LinearLayout mainRoot, screenContainer;
    private ImageButton btnTopBack;
    private TextView tvHeaderTitle, btnFancyToggle, btnTopLang, btnTopSettings;

    // Navigation States: HOME, TRACKING_MENU, LITERACY_MENU, HUB_LEDGER, HUB_MONTHLY, HUB_BUDGETS, HUB_ACCOUNTS, HUB_CALENDAR, HUB_RECORDS, SETTINGS
    private String currentScreen = "HOME";
    private boolean monthlyShowExpenses = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        prefs = new PayFloPrefs(this);
        LocaleListCompat locales = LocaleListCompat.forLanguageTags(prefs.getLang());
        AppCompatDelegate.setApplicationLocales(locales);
        setTheme(prefs.isDark() ? R.style.Theme_PayFlo_Dark : R.style.Theme_PayFlo_Light);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        mainRoot = findViewById(R.id.mainRoot);
        screenContainer = findViewById(R.id.screenContainer);
        btnTopBack = findViewById(R.id.btnTopBack);
        tvHeaderTitle = findViewById(R.id.tvHeaderTitle);
        btnFancyToggle = findViewById(R.id.btnFancyToggle);
        btnTopLang = findViewById(R.id.btnTopLang);
        btnTopSettings = findViewById(R.id.btnTopSettings);

        applyPaletteToTopBar();

        btnTopBack.setOnClickListener(v -> handleBackNavigation());
        btnFancyToggle.setOnClickListener(v -> {
            prefs.toggleFancy();
            applyPaletteToTopBar();
            renderScreen();
        });
        btnTopLang.setOnClickListener(v -> {
            prefs.cycleLang();
            recreate();
        });
        btnTopSettings.setOnClickListener(v -> navigateTo("SETTINGS"));

        renderScreen();
    }

    private void applyPaletteToTopBar() {
        boolean dark = prefs.isDark();
        boolean fancy = prefs.isFancy();
        mainRoot.setBackgroundColor(ContextCompat.getColor(this, dark ? R.color.dark_bg : R.color.light_bg));
        tvHeaderTitle.setTextColor(ContextCompat.getColor(this, dark ? R.color.dark_text_primary : R.color.light_text_primary));
        btnFancyToggle.setText(fancy ? R.string.mode_fancy : R.string.mode_plain);
        btnFancyToggle.setTextColor(ContextCompat.getColor(this, dark ? R.color.electric_blue : R.color.sky_blue));
        btnFancyToggle.setBackgroundResource(getCardBg());
        btnTopLang.setText(prefs.getLang().toUpperCase(Locale.US));
        btnTopLang.setTextColor(ContextCompat.getColor(this, dark ? R.color.fuchsia_pink : R.color.rose_pink));
        btnTopLang.setBackgroundResource(getCardBg());
        btnTopSettings.setTextColor(ContextCompat.getColor(this, dark ? R.color.amethyst_purple : R.color.lavender_purple));
        btnTopSettings.setBackgroundResource(getCardBg());
    }

    private int getCardBg() {
        if (prefs.isDark()) {
            return prefs.isFancy() ? R.drawable.bg_hud_fancy_dark : R.drawable.bg_hud_plain_dark;
        } else {
            return prefs.isFancy() ? R.drawable.bg_hud_fancy_light : R.drawable.bg_hud_plain_light;
        }
    }

    private int primaryText() {
        return ContextCompat.getColor(this, prefs.isDark() ? R.color.dark_text_primary : R.color.light_text_primary);
    }

    private int secondaryText() {
        return ContextCompat.getColor(this, prefs.isDark() ? R.color.dark_text_secondary : R.color.light_text_secondary);
    }

    private int blueAccent() {
        return ContextCompat.getColor(this, prefs.isDark() ? R.color.electric_blue : R.color.sky_blue);
    }

    private int purpleAccent() {
        return ContextCompat.getColor(this, prefs.isDark() ? R.color.amethyst_purple : R.color.lavender_purple);
    }

    private int pinkAccent() {
        return ContextCompat.getColor(this, prefs.isDark() ? R.color.fuchsia_pink : R.color.rose_pink);
    }

    private void navigateTo(String screen) {
        currentScreen = screen;
        renderScreen();
    }

    private void handleBackNavigation() {
        if (currentScreen.startsWith("HUB_")) {
            navigateTo("TRACKING_MENU");
        } else {
            navigateTo("HOME");
        }
    }

    @Override
    public void onBackPressed() {
        if (!"HOME".equals(currentScreen)) {
            handleBackNavigation();
        } else {
            super.onBackPressed();
        }
    }

    private String formatRupees(long amount) {
        NumberFormat nf = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
        nf.setMaximumFractionDigits(0);
        return nf.format(amount);
    }

    private List<String[]> parseEntries() {
        List<String[]> list = new ArrayList<>();
        String raw = prefs.getEntriesRaw();
        if (raw.isEmpty()) return list;
        for (String row : raw.split(";")) {
            String[] parts = row.split("\\|");
            if (parts.length >= 4) list.add(parts);
        }
        return list;
    }

    private void renderScreen() {
        screenContainer.removeAllViews();
        btnTopBack.setVisibility("HOME".equals(currentScreen) ? View.GONE : View.VISIBLE);

        switch (currentScreen) {
            case "HOME":
                renderHome();
                break;
            case "TRACKING_MENU":
                renderTrackingHubList();
                break;
            case "LITERACY_MENU":
                renderLiteracyPlaceholder();
                break;
            case "HUB_LEDGER":
                renderLedgerHub();
                break;
            case "HUB_MONTHLY":
                renderMonthlyRingHub();
                break;
            case "HUB_BUDGETS":
                renderBudgetsHub();
                break;
            case "HUB_ACCOUNTS":
                renderAccountsHub();
                break;
            case "HUB_CALENDAR":
                renderCalendarHub();
                break;
            case "HUB_RECORDS":
                renderRecordsPdfHub();
                break;
            case "SETTINGS":
                renderSettings();
                break;
        }
    }

    // 1. HOME SCREEN: Snapshot + ONLY Two Main Choices (TRACKING & LITERACY)
    private void renderHome() {
        long income = 0, expense = 0;
        for (String[] e : parseEntries()) {
            long val = Long.parseLong(e[2]);
            if ("IN".equals(e[0])) income += val;
            else if ("EX".equals(e[0])) expense += val;
        }
        long balance = income - expense;

        LinearLayout snap = makeCard();
        snap.addView(makeLabel(getString(R.string.snapshot_title), 12, purpleAccent(), true));
        snap.addView(makeLabel(getString(R.string.current_balance) + ": " + formatRupees(balance), 22, primaryText(), true));
        snap.addView(makeLabel(getString(R.string.total_income) + ": " + formatRupees(income) + "   |   " +
                getString(R.string.total_expenses) + ": " + formatRupees(expense), 14, blueAccent(), true));
        snap.addView(makeLabel(getString(R.string.calc_note), 11, secondaryText(), false));
        screenContainer.addView(snap);

        // Option 1: TRACKING
        LinearLayout trackingCard = makeCard();
        trackingCard.addView(makeLabel("âœ¦ " + getString(R.string.main_tracking), 20, blueAccent(), true));
        trackingCard.addView(makeLabel(getString(R.string.main_tracking_desc), 13, secondaryText(), false));
        trackingCard.setOnClickListener(v -> navigateTo("TRACKING_MENU"));
        screenContainer.addView(trackingCard);

        // Option 2: LITERACY
        LinearLayout literacyCard = makeCard();
        literacyCard.addView(makeLabel("âœ¦ " + getString(R.string.main_literacy), 20, pinkAccent(), true));
        literacyCard.addView(makeLabel(getString(R.string.main_literacy_desc), 13, secondaryText(), false));
        literacyCard.setOnClickListener(v -> navigateTo("LITERACY_MENU"));
        screenContainer.addView(literacyCard);
    }

    // 2. TRACKING HUB SELECTOR (All Tracking Hubs inside TRACKING)
    private void renderTrackingHubList() {
        screenContainer.addView(makeLabel("âœ¦ " + getString(R.string.main_tracking), 18, blueAccent(), true));

        addHubCard(R.string.hub_ledger, R.string.hub_ledger_desc, blueAccent(), "HUB_LEDGER");
        addHubCard(R.string.hub_monthly, R.string.hub_monthly_desc, pinkAccent(), "HUB_MONTHLY");
        addHubCard(R.string.hub_budgets, R.string.hub_budgets_desc, purpleAccent(), "HUB_BUDGETS");
        addHubCard(R.string.hub_accounts, R.string.hub_accounts_desc, blueAccent(), "HUB_ACCOUNTS");
        addHubCard(R.string.hub_calendar, R.string.hub_calendar_desc, purpleAccent(), "HUB_CALENDAR");
        addHubCard(R.string.hub_records, R.string.hub_records_desc, pinkAccent(), "HUB_RECORDS");
    }

    private void addHubCard(int titleRes, int descRes, int titleColor, String target) {
        LinearLayout card = makeCard();
        card.addView(makeLabel(getString(titleRes), 17, titleColor, true));
        card.addView(makeLabel(getString(descRes), 13, secondaryText(), false));
        card.setOnClickListener(v -> navigateTo(target));
        screenContainer.addView(card);
    }

    // 2a. Money & Ledger Hub
    private void renderLedgerHub() {
        screenContainer.addView(makeLabel(getString(R.string.hub_ledger), 18, blueAccent(), true));

        LinearLayout form = makeCard();
        EditText etCat = makeInput("Category (e.g. Food, Salary, Rent)");
        EditText etAmt = makeInput("Amount in â‚¹");
        etAmt.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        form.addView(etCat);
        form.addView(etAmt);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        Button btnAddEx = makeActionBtn("+ Expense (â‚¹)", pinkAccent());
        Button btnAddIn = makeActionBtn("+ Income (â‚¹)", blueAccent());
        btnAddEx.setOnClickListener(v -> saveEntryFromForm("EX", etCat, etAmt));
        btnAddIn.setOnClickListener(v -> saveEntryFromForm("IN", etCat, etAmt));
        btnRow.addView(btnAddEx);
        btnRow.addView(btnAddIn);
        form.addView(btnRow);
        screenContainer.addView(form);

        for (String[] e : parseEntries()) {
            LinearLayout row = makeCard();
            boolean isIn = "IN".equals(e[0]);
            String prefix = isIn ? "+ " : "- ";
            row.addView(makeLabel(e[1] + " (" + e[3] + ")", 15, primaryText(), true));
            row.addView(makeLabel(prefix + formatRupees(Long.parseLong(e[2])), 15, isIn ? blueAccent() : pinkAccent(), true));
            screenContainer.addView(row);
        }
    }

    private void saveEntryFromForm(String type, EditText etCat, EditText etAmt) {
        String cat = etCat.getText().toString().trim();
        String amtStr = etAmt.getText().toString().trim();
        if (cat.isEmpty() || amtStr.isEmpty()) {
            Toast.makeText(this, "Enter category and â‚¹ amount", Toast.LENGTH_SHORT).show();
            return;
        }
        prefs.addEntry(type, cat, Double.parseDouble(amtStr), "2026-12-12");
        renderScreen();
    }

    // 2b. Monthly History & Ring Chart Hub (Inspired by Reference Design 1 + Anime HUD)
    private void renderMonthlyRingHub() {
        long total = 0;
        List<String[]> filtered = new ArrayList<>();
        for (String[] e : parseEntries()) {
            if ((monthlyShowExpenses && "EX".equals(e[0])) || (!monthlyShowExpenses && "IN".equals(e[0]))) {
                filtered.add(e);
                total += Long.parseLong(e[2]);
            }
        }

        LinearLayout headerCard = makeCard();
        headerCard.addView(makeLabel("December 2026   â€¢   " + (monthlyShowExpenses ? "- " : "+ ") + formatRupees(total), 18, primaryText(), true));
        screenContainer.addView(headerCard);

        // Ring / Donut Chart
        RingChartView ring = new RingChartView(this);
        LinearLayout.LayoutParams ringLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 520);
        ring.setLayoutParams(ringLp);

        float[] vals = new float[Math.max(1, filtered.size())];
        int[] cols = new int[]{pinkAccent(), purpleAccent(), blueAccent()};
        if (filtered.isEmpty()) {
            vals[0] = 1f;
        } else {
            for (int i = 0; i < filtered.size(); i++) vals[i] = Float.parseFloat(filtered.get(i)[2]);
        }
        ring.setChartData(vals, cols, formatRupees(total), primaryText());
        screenContainer.addView(ring);

        // Expenses / Income Switch Tabs
        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        Button tabEx = makeActionBtn(getString(R.string.tab_expenses), monthlyShowExpenses ? pinkAccent() : purpleAccent());
        Button tabIn = makeActionBtn(getString(R.string.tab_income), !monthlyShowExpenses ? blueAccent() : purpleAccent());
        tabEx.setOnClickListener(v -> { monthlyShowExpenses = true; renderScreen(); });
        tabIn.setOnClickListener(v -> { monthlyShowExpenses = false; renderScreen(); });
        tabs.addView(tabEx);
        tabs.addView(tabIn);
        screenContainer.addView(tabs);

        // Category Breakdown Rows
        for (int i = 0; i < filtered.size(); i++) {
            String[] e = filtered.get(i);
            long val = Long.parseLong(e[2]);
            int pct = total > 0 ? (int) ((val * 100) / total) : 0;
            LinearLayout row = makeCard();
            row.addView(makeLabel(e[1] + "  [" + pct + "%]", 15, primaryText(), true));
            row.addView(makeLabel((monthlyShowExpenses ? "- " : "+ ") + formatRupees(val) + "  â€¢  " + e[3], 13, cols[i % cols.length], true));
            screenContainer.addView(row);
        }
    }

    // 2c. Budgets & Forecast Hub
    private void renderBudgetsHub() {
        screenContainer.addView(makeLabel(getString(R.string.hub_budgets), 18, purpleAccent(), true));
        LinearLayout c1 = makeCard();
        c1.addView(makeLabel("Monthly Envelope Budget: â‚¹30,000", 16, primaryText(), true));
        c1.addView(makeLabel("Status: Active â€¢ Carry-forward enabled â€¢ Pay-cycle: 1stâ€“31st", 13, blueAccent(), false));
        screenContainer.addView(c1);
    }

    // 2d. Accounts & Wealth Hub
    private void renderAccountsHub() {
        screenContainer.addView(makeLabel(getString(R.string.hub_accounts), 18, blueAccent(), true));
        LinearLayout c1 = makeCard();
        c1.addView(makeLabel("Cash Wallet: â‚¹4,500  |  Primary Bank: â‚¹35,820", 15, primaryText(), true));
        c1.addView(makeLabel("FD / Savings Goal: â‚¹50,000  â€¢  Net Worth Tracked Offline", 13, purpleAccent(), false));
        screenContainer.addView(c1);
    }

    // 2e. Calendar & Bills Hub (with Show / Hide Calendar toggle)
    private void renderCalendarHub() {
        screenContainer.addView(makeLabel(getString(R.string.hub_calendar), 18, purpleAccent(), true));

        Button btnToggle = makeActionBtn(getString(R.string.btn_toggle_cal), blueAccent());
        CalendarView cal = new CalendarView(this);
        cal.setVisibility(View.VISIBLE);
        btnToggle.setOnClickListener(v -> cal.setVisibility(cal.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE));

        screenContainer.addView(btnToggle);
        screenContainer.addView(cal);

        LinearLayout bills = makeCard();
        bills.addView(makeLabel("Upcoming EMI & Bills", 15, pinkAccent(), true));
        bills.addView(makeLabel("â€¢ Internet & Mobile Plan â€” â‚¹999 (Due 15th â€¢ Pending)", 13, primaryText(), false));
        screenContainer.addView(bills);
    }

    // 2f. Records & Offline PDF Hub (PDF only - no Excel/CSV)
    private void renderRecordsPdfHub() {
        screenContainer.addView(makeLabel(getString(R.string.hub_records), 18, pinkAccent(), true));

        LinearLayout card = makeCard();
        card.addView(makeLabel("Offline PDF Statement Generator (â‚¹)", 16, primaryText(), true));
        card.addView(makeLabel("Exports your ledger summary directly to Downloads/PayFlo_Report.pdf", 13, secondaryText(), false));

        Button btnPdf = makeActionBtn(getString(R.string.btn_export_pdf), pinkAccent());
        btnPdf.setOnClickListener(v -> exportOfflinePdf());
        card.addView(btnPdf);
        screenContainer.addView(card);
    }

    private void exportOfflinePdf() {
        try {
            PdfDocument doc = new PdfDocument();
            PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(595, 842, 1).create();
            PdfDocument.Page page = doc.startPage(info);
            Canvas c = page.getCanvas();
            Paint p = new Paint();
            p.setTextSize(18f);
            p.setFakeBoldText(true);
            c.drawText("PayFlo Offline Financial Report (INR)", 40, 50, p);

            p.setTextSize(12f);
            p.setFakeBoldText(false);
            int y = 90;
            for (String[] e : parseEntries()) {
                c.drawText(e[3] + "  |  " + e[0] + "  |  " + e[1] + "  |  Rs. " + e[2], 40, y, p);
                y += 22;
            }
            doc.finishPage(page);

            File dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
            if (!dir.exists()) dir.mkdirs();
            File out = new File(dir, "PayFlo_Report.pdf");
            FileOutputStream fos = new FileOutputStream(out);
            doc.writeTo(fos);
            doc.close();
            fos.close();
            Toast.makeText(this, "Saved: " + out.getAbsolutePath(), Toast.LENGTH_LONG).show();
        } catch (Exception ex) {
            Toast.makeText(this, "PDF Export Error: " + ex.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    // 3. LITERACY ENTRY (Ready for Phase 2 Solo Leveling Expansion)
    private void renderLiteracyPlaceholder() {
        LinearLayout sysCard = makeCard();
        sysCard.addView(makeLabel("[SYSTEM: LITERACY HUBS]", 18, purpleAccent(), true));
        sysCard.addView(makeLabel(getString(R.string.literacy_phase2_note), 14, primaryText(), false));
        screenContainer.addView(sysCard);
    }

    // 4. SETTINGS SCREEN
    private void renderSettings() {
        screenContainer.addView(makeLabel(getString(R.string.settings_title), 18, purpleAccent(), true));

        Button btnTheme = makeActionBtn(getString(R.string.toggle_theme), blueAccent());
        btnTheme.setOnClickListener(v -> {
            prefs.toggleDark();
            recreate();
        });
        screenContainer.addView(btnTheme);
    }

    // UI Helper Builders
    private LinearLayout makeCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(36, 32, 36, 32);
        card.setBackgroundResource(getCardBg());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, 24);
        card.setLayoutParams(lp);
        return card;
    }

    private TextView makeLabel(String text, int sp, int color, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(sp);
        tv.setTextColor(color);
        tv.setFakeBoldText(bold);
        tv.setPadding(0, 4, 0, 6);
        return tv;
    }

    private EditText makeInput(String hint) {
        EditText et = new EditText(this);
        et.setHint(hint);
        et.setTextColor(primaryText());
        et.setHintTextColor(secondaryText());
        et.setPadding(24, 20, 24, 20);
        et.setBackgroundResource(getCardBg());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, 16);
        et.setLayoutParams(lp);
        return et;
    }

    private Button makeActionBtn(String text, int bgColor) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(ContextCompat.getColor(this, prefs.isDark() ? R.color.dark_bg : R.color.light_card));
        b.setBackgroundColor(bgColor);
        b.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(6, 8, 6, 8);
        b.setLayoutParams(lp);
        return b;
    }
}