package com.payflo.app;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class PayFloStore {
    private static final String PREFS = "payflo_offline_vault_v2";
    private final SharedPreferences prefs;

    public PayFloStore(Context ctx) {
        prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public boolean hasPassword() {
        return prefs.contains("pwd_hash");
    }

    public void setPassword(String raw) {
        prefs.edit().putString("pwd_hash", sha256(raw)).apply();
    }

    public boolean verifyPassword(String raw) {
        String saved = prefs.getString("pwd_hash", "");
        return !saved.isEmpty() && saved.equals(sha256(raw));
    }

    private String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) hex.append(String.format("%02x", b));
            return hex.toString();
        } catch (Exception e) {
            return "";
        }
    }

    public boolean isDarkMode() {
        return prefs.getBoolean("dark_mode", true);
    }

    public void setDarkMode(boolean enabled) {
        prefs.edit().putBoolean("dark_mode", enabled).apply();
    }

    public boolean isFancyMode() {
        return prefs.getBoolean("fancy_mode", true);
    }

    public void setFancyMode(boolean enabled) {
        prefs.edit().putBoolean("fancy_mode", enabled).apply();
    }

    public boolean isCalendarVisible() {
        return prefs.getBoolean("cal_visible", true);
    }

    public void setCalendarVisible(boolean visible) {
        prefs.edit().putBoolean("cal_visible", visible).apply();
    }

    public double getBudgetLimit() {
        return Double.longBitsToDouble(prefs.getLong("budget_limit", Double.doubleToLongBits(20000.0)));
    }

    public void setBudgetLimit(double limit) {
        prefs.edit().putLong("budget_limit", Double.doubleToLongBits(limit)).apply();
    }

    public String todayString() {
        return new SimpleDateFormat("dd MMM yyyy", Locale.US).format(new Date());
    }

    public void addTransaction(String title, double amount, boolean isIncome, String source) {
        try {
            JSONArray arr = new JSONArray(prefs.getString("ledger", "[]"));
            JSONObject obj = new JSONObject();
            obj.put("title", title);
            obj.put("amount", amount);
            obj.put("income", isIncome);
            obj.put("source", source);
            obj.put("date", todayString());
            arr.put(obj);
            prefs.edit().putString("ledger", arr.toString()).apply();
        } catch (Exception ignored) {}
    }

    public void addEmiRecord(String title, double amount, String dueDate) {
        try {
            JSONArray arr = new JSONArray(prefs.getString("emis", "[]"));
            JSONObject obj = new JSONObject();
            obj.put("title", title);
            obj.put("amount", amount);
            obj.put("date", dueDate);
            arr.put(obj);
            prefs.edit().putString("emis", arr.toString()).apply();
        } catch (Exception ignored) {}
    }

    public double getTotalIncome() {
        double sum = 0;
        try {
            JSONArray arr = new JSONArray(prefs.getString("ledger", "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                if (o.optBoolean("income", false)) sum += o.optDouble("amount", 0);
            }
        } catch (Exception ignored) {}
        return sum;
    }

    public double getTotalExpense() {
        double sum = 0;
        try {
            JSONArray arr = new JSONArray(prefs.getString("ledger", "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                if (!o.optBoolean("income", false)) sum += o.optDouble("amount", 0);
            }
        } catch (Exception ignored) {}
        return sum;
    }

    public String getFormattedLedger(int maxItems) {
        StringBuilder sb = new StringBuilder();
        try {
            JSONArray arr = new JSONArray(prefs.getString("ledger", "[]"));
            if (arr.length() == 0) return "No entries recorded yet.";
            int stop = Math.max(0, arr.length() - maxItems);
            for (int i = arr.length() - 1; i >= stop; i--) {
                JSONObject o = arr.getJSONObject(i);
                String sign = o.optBoolean("income") ? "+" : "-";
                String date = o.optString("date", "");
                sb.append(String.format(Locale.US, "%s â‚¹%.2f  â€¢  %s (%s) [%s]\n",
                        sign, o.optDouble("amount"), o.optString("title"), date, o.optString("source")));
            }
        } catch (Exception ignored) {}
        return sb.toString().trim();
    }

    public String getFormattedEmis(int maxItems) {
        StringBuilder sb = new StringBuilder();
        try {
            JSONArray arr = new JSONArray(prefs.getString("emis", "[]"));
            if (arr.length() == 0) return "No EMIs or scheduled obligations added yet.";
            int stop = Math.max(0, arr.length() - maxItems);
            for (int i = arr.length() - 1; i >= stop; i--) {
                JSONObject o = arr.getJSONObject(i);
                sb.append(String.format(Locale.US, "â€¢ %s  â€”  â‚¹%.2f  (Due: %s)\n",
                        o.optString("title"), o.optDouble("amount"), o.optString("date")));
            }
        } catch (Exception ignored) {}
        return sb.toString().trim();
    }

    public List<String> getExportLines() {
        List<String> lines = new ArrayList<>();
        double inc = getTotalIncome();
        double exp = getTotalExpense();
        lines.add("PAYFLO OFFLINE FINANCE REPORT");
        lines.add("Generated on: " + todayString());
        lines.add("--------------------------------------------------");
        lines.add(String.format(Locale.US, "Total Salary / Income : Rs. %.2f", inc));
        lines.add(String.format(Locale.US, "Total Expenses        : Rs. %.2f", exp));
        lines.add(String.format(Locale.US, "Net Available Balance : Rs. %.2f", (inc - exp)));
        lines.add("--------------------------------------------------");
        lines.add("EXPENSES & INCOME LEDGER:");
        try {
            JSONArray arr = new JSONArray(prefs.getString("ledger", "[]"));
            if (arr.length() == 0) lines.add("  (No transactions recorded)");
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                String type = o.optBoolean("income") ? "INCOME " : "EXPENSE";
                lines.add(String.format(Locale.US, "  [%s] %s | Rs. %.2f | %s",
                        o.optString("date", "-"), type, o.optDouble("amount"), o.optString("title")));
            }
        } catch (Exception ignored) {}
        lines.add("--------------------------------------------------");
        lines.add("EMI & SCHEDULED CALENDAR RECORDS:");
        try {
            JSONArray emis = new JSONArray(prefs.getString("emis", "[]"));
            if (emis.length() == 0) lines.add("  (No EMI records added)");
            for (int i = 0; i < emis.length(); i++) {
                JSONObject o = emis.getJSONObject(i);
                lines.add(String.format(Locale.US, "  [Due: %s] Rs. %.2f | %s",
                        o.optString("date"), o.optDouble("amount"), o.optString("title")));
            }
        } catch (Exception ignored) {}
        return lines;
    }
}