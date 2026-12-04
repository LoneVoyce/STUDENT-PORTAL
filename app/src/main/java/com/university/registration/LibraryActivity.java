package com.university.registration;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.database.FirebaseDatabase;
import java.util.Calendar;

public class LibraryActivity extends AppCompatActivity {

    EditText etIsbn, etAuthor, etTitle, etBorrow, etReturn, etStudentId;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_library);

        etIsbn = findViewById(R.id.etIsbn);
        etAuthor = findViewById(R.id.etAuthor);
        etTitle = findViewById(R.id.etTitle);
        etBorrow = findViewById(R.id.etBorrow);
        etReturn = findViewById(R.id.etReturn);
        etStudentId = findViewById(R.id.etStudentId);

        String id = getIntent().getStringExtra("idNo");
        if (id != null) etStudentId.setText(id);

        etBorrow.setOnClickListener(v -> pickDate(etBorrow));
        etReturn.setOnClickListener(v -> pickDate(etReturn));

        findViewById(R.id.btnNext).setOnClickListener(v -> save());
    }

    private void pickDate(EditText target) {
        Calendar c = Calendar.getInstance();
        new DatePickerDialog(this, (view, y, m, d) ->
                target.setText(String.format("%04d-%02d-%02d", y, m + 1, d)),
                c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH))
                .show();
    }

    private void save() {
        String sid = etStudentId.getText().toString().trim();
        if (sid.isEmpty() || etIsbn.getText().toString().trim().isEmpty()
                || etTitle.getText().toString().trim().isEmpty()) {
            Toast.makeText(this, "ISBN, Title and Student ID are required", Toast.LENGTH_SHORT).show();
            return;
        }

        // push().getKey() creates the unique key locally, no internet needed
        String key = FirebaseDatabase.getInstance().getReference("library").push().getKey();

        // 1. Save to the local SQLite database first (works offline)
        DatabaseHelper db = DatabaseHelper.get(this);
        db.saveLibrary(key,
                etIsbn.getText().toString().trim(),
                etAuthor.getText().toString().trim(),
                etTitle.getText().toString().trim(),
                etBorrow.getText().toString(),
                etReturn.getText().toString(),
                sid);

        // 2. Push to Firebase (queued by Firebase if offline)
        db.syncPending();

        Intent i = new Intent(this, HostelActivity.class);
        i.putExtra("idNo", sid);
        startActivity(i);
    }
}