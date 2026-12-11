package com.payflo.app;

import android.content.ContentValues;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class RecordsHubActivity extends AppCompatActivity {
    private PayFloStore store;
    private TextView tvStatus;

    private final ActivityResultLauncher<String[]> statementPicker =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), this::importStatementUri);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new PayFloStore(this);
        setContentView(R.layout.activity_records_hub);

        int bg = store.isFancyMode() ? R.drawable.bg_glass_fancy : R.drawable.bg_card_plain;
        ((LinearLayout) findViewById(R.id.cardHubImport)).setBackgroundResource(bg);
        ((LinearLayout) findViewById(R.id.cardHubExport)).setBackgroundResource(bg);

        tvStatus = findViewById(R.id.tvHubStatus);

        findViewById(R.id.btnBackHub).setOnClickListener(v -> finish());

        findViewById(R.id.btnHubImport).setOnClickListener(v ->
                statementPicker.launch(new String[]{"text/*", "application/pdf", "application/vnd.ms-excel"}));

        findViewById(R.id.btnHubExportPdf).setOnClickListener(v -> exportPdfReport());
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
            tvStatus.setText("Imported " + imported + " rows into your offline vault.");
            Toast.makeText(this, "Imported " + imported + " entries", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "Could not read statement file", Toast.LENGTH_SHORT).show();
        }
    }

    private void exportPdfReport() {
        List<String> lines = store.getExportLines();
        PdfDocument pdf = new PdfDocument();
        Paint paint = new Paint();
        paint.setColor(Color.rgb(19, 42, 36));
        paint.setTextSize(12f);

        int pageNum = 1;
        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(595, 842, pageNum).create();
        PdfDocument.Page page = pdf.startPage(pageInfo);
        Canvas canvas = page.getCanvas();
        int y = 45;

        for (String line : lines) {
            if (y > 790) {
                pdf.finishPage(page);
                pageNum++;
                pageInfo = new PdfDocument.PageInfo.Builder(595, 842, pageNum).create();
                page = pdf.startPage(pageInfo);
                canvas = page.getCanvas();
                y = 45;
            }
            canvas.drawText(line, 36, y, paint);
            y += 20;
        }
        pdf.finishPage(page);

        String fileName = "PayFlo_Report_" + System.currentTimeMillis() + ".pdf";
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
                values.put(MediaStore.Downloads.MIME_TYPE, "application/pdf");
                values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (uri != null) {
                    try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                        pdf.writeTo(out);
                    }
                }
            } else {
                File dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                File file = new File(dir, fileName);
                try (FileOutputStream out = new FileOutputStream(file)) {
                    pdf.writeTo(out);
                }
            }
            pdf.close();
            tvStatus.setText("Saved to Downloads: " + fileName);
            Toast.makeText(this, "PDF saved in Downloads folder!", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            pdf.close();
            Toast.makeText(this, "PDF export error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}