package com.payflo.app;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;

public class PayFloStore {
    private static final String PREFS = "payflo_offline_vault";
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

    public double getBudgetLimit() {
        return Double.longBitsToDouble(prefs.getLong("budget_limit", Double.doubleToLongBits(20000.0)));
    }

    public void setBudgetLimit(double limit) {
        prefs.edit().putLong("budget_limit", Double.doubleToLongBits(limit)).apply();
    }

    public void addTransaction(String title, double amount, boolean isIncome, String source) {
        try {
            JSONArray arr = new JSONArray(prefs.getString("ledger", "[]"));
            JSONObject obj = new JSONObject();
            obj.put("title", title);
            obj.put("amount", amount);
            obj.put("income", isIncome);
            obj.put("source", source);
            arr.put(obj);
            prefs.edit().putString("ledger", arr.toString()).apply();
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

    public String getFormattedLedger() {
        StringBuilder sb = new StringBuilder();
        try {
            JSONArray arr = new JSONArray(prefs.getString("ledger", "[]"));
            if (arr.length() == 0) return "No entries yet. Add manually or upload a statement.";
            for (int i = arr.length() - 1; i >= Math.max(0, arr.length() - 25); i--) {
                JSONObject o = arr.getJSONObject(i);
                String sign = o.optBoolean("income") ? "+" : "-";
                sb.append(String.format(Locale.US, "%s â‚¹%.2f  â€¢  %s [%s]\n",
                        sign, o.optDouble("amount"), o.optString("title"), o.optString("source")));
            }
        } catch (Exception ignored) {}
        return sb.toString().trim();
    }
}