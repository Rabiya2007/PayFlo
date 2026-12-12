package com.rrworks.payflo;

import android.content.Context;
import android.content.SharedPreferences;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public class PayFloPrefs {
    private static final String PREF = "payflo_vault_prefs";
    private final SharedPreferences sp;

    public PayFloPrefs(Context ctx) {
        sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public boolean hasPassword() {
        return sp.contains("pwd_hash");
    }

    public void setPassword(String raw) {
        sp.edit().putString("pwd_hash", sha256(raw)).apply();
    }

    public boolean checkPassword(String raw) {
        String saved = sp.getString("pwd_hash", "");
        return !saved.isEmpty() && saved.equals(sha256(raw));
    }

    public boolean isFancy() {
        return sp.getBoolean("fancy_mode", true);
    }

    public void toggleFancy() {
        sp.edit().putBoolean("fancy_mode", !isFancy()).apply();
    }

    public boolean isDark() {
        return sp.getBoolean("dark_mode", true);
    }

    public void toggleDark() {
        sp.edit().putBoolean("dark_mode", !isDark()).apply();
    }

    public String getLang() {
        return sp.getString("app_lang", "en");
    }

    public void setLang(String code) {
        sp.edit().putString("app_lang", code).apply();
    }

    public void cycleLang() {
        String cur = getLang();
        if ("en".equals(cur)) setLang("kn");
        else if ("kn".equals(cur)) setLang("hi");
        else setLang("en");
    }

    public String getEntriesRaw() {
        return sp.getString("ledger_entries",
                "IN|Salary|65000|2026-12-01;" +
                "EX|Food & Dining|8450|2026-12-04;" +
                "EX|Entertainment & Media|6200|2026-12-06;" +
                "EX|Travel & Transport|4800|2026-12-08;" +
                "EX|Shopping & Clothes|3230|2026-12-10;" +
                "EX|Bills & Subscriptions|2000|2026-12-11");
    }

    public void addEntry(String type, String category, double amount, String date) {
        String current = getEntriesRaw();
        String item = type + "|" + category.replace("|", " ").replace(";", " ") + "|" + (long) amount + "|" + date;
        String updated = current.isEmpty() ? item : item + ";" + current;
        sp.edit().putString("ledger_entries", updated).apply();
    }

    private String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return String.valueOf(input.hashCode());
        }
    }
}