package com.university.registration;

import android.content.Context;
import android.os.Bundle;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintManager;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.database.*;

public class ReportActivity extends AppCompatActivity {

    EditText etId;
    WebView printView; // keep a reference so it isn't garbage-collected mid-print

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_report);
        etId = findViewById(R.id.etId);

        findViewById(R.id.btnOne).setOnClickListener(v -> {
            String id = etId.getText().toString().trim();
            if (id.isEmpty()) {
                Toast.makeText(this, "Enter a student ID", Toast.LENGTH_SHORT).show();
                return;
            }
            FirebaseDatabase.getInstance().getReference("students").child(id)
                    .addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override public void onDataChange(DataSnapshot s) {
                            if (!s.exists()) {
                                Toast.makeText(ReportActivity.this,
                                        "No student with that ID", Toast.LENGTH_SHORT).show();
                                return;
                            }
                            printHtml("Student " + id, "<h2>Registration Summary</h2>" + table(s, true));
                        }
                        @Override public void onCancelled(DatabaseError e) { }
                    });
        });

        findViewById(R.id.btnAll).setOnClickListener(v ->
                FirebaseDatabase.getInstance().getReference("students")
                        .addListenerForSingleValueEvent(new ValueEventListener() {
                            @Override public void onDataChange(DataSnapshot all) {
                                StringBuilder h = new StringBuilder("<h2>All Registered Students</h2>");
                                h.append("<table border='1' cellpadding='6' style='border-collapse:collapse;width:100%'>")
                                        .append("<tr><th>ID</th><th>Name</th><th>Reg No</th><th>Gender</th>")
                                        .append("<th>Course</th><th>Department</th><th>Status</th></tr>");
                                for (DataSnapshot s : all.getChildren()) {
                                    h.append("<tr>")
                                            .append(td(s, "idNo")).append(td(s, "name"))
                                            .append(td(s, "regNo")).append(td(s, "gender"))
                                            .append(td(s, "course")).append(td(s, "department"))
                                            .append(td(s, "status")).append("</tr>");
                                }
                                h.append("</table>");
                                printHtml("All students", h.toString());
                            }
                            @Override public void onCancelled(DatabaseError e) { }
                        }));
    }

    private String val(DataSnapshot s, String k) {
        Object o = s.child(k).getValue();
        String t = o == null ? "" : o.toString();
        return t.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private String td(DataSnapshot s, String k) { return "<td>" + val(s, k) + "</td>"; }

    private String table(DataSnapshot s, boolean full) {
        String[][] rows = {
                {"ID No", "idNo"}, {"Full Names", "name"}, {"Reg No", "regNo"},
                {"Gender", "gender"}, {"Course", "course"},
                {"Department", "department"}, {"Status", "status"}};
        StringBuilder h = new StringBuilder(
                "<table border='1' cellpadding='8' style='border-collapse:collapse;width:100%'>");
        for (String[] r : rows) {
            h.append("<tr><th align='left'>").append(r[0]).append("</th>")
                    .append(td(s, r[1])).append("</tr>");
        }
        return h.append("</table>").toString();
    }

    private void printHtml(String jobName, String body) {
        printView = new WebView(this);
        printView.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView view, String url) {
                PrintManager pm = (PrintManager) getSystemService(Context.PRINT_SERVICE);
                PrintDocumentAdapter adapter = view.createPrintDocumentAdapter(jobName);
                pm.print(jobName, adapter, new PrintAttributes.Builder().build());
            }
        });
        printView.loadDataWithBaseURL(null,
                "<html><body style='font-family:sans-serif'>" + body + "</body></html>",
                "text/html", "UTF-8", null);
    }
}