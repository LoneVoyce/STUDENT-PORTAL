package com.university.registration;

import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.database.*;
import java.util.HashMap;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    EditText etName, etId, etReg;
    RadioGroup rgGender;
    Spinner spCourse, spDept;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_main);

        etName = findViewById(R.id.etName);
        etId = findViewById(R.id.etId);
        etReg = findViewById(R.id.etReg);
        rgGender = findViewById(R.id.rgGender);
        spCourse = findViewById(R.id.spCourse);
        spDept = findViewById(R.id.spDept);

        spCourse.setAdapter(ArrayAdapter.createFromResource(this,
                R.array.courses, android.R.layout.simple_spinner_dropdown_item));
        spDept.setAdapter(ArrayAdapter.createFromResource(this,
                R.array.departments, android.R.layout.simple_spinner_dropdown_item));

        findViewById(R.id.btnNext).setOnClickListener(v -> save());
        findViewById(R.id.btnReports).setOnClickListener(v ->
                startActivity(new Intent(this, ReportActivity.class)));
    }

    private void save() {
        String name = etName.getText().toString().trim();
        String id = etId.getText().toString().trim();
        String reg = etReg.getText().toString().trim();
        int checked = rgGender.getCheckedRadioButtonId();

        if (name.isEmpty() || id.isEmpty() || reg.isEmpty() || checked == -1) {
            Toast.makeText(this, "Fill in all fields", Toast.LENGTH_SHORT).show();
            return;
        }
        // Firebase keys cannot contain . # $ [ ] /
        if (!id.matches("[A-Za-z0-9_-]+")) {
            Toast.makeText(this, "ID No: letters, digits, - or _ only", Toast.LENGTH_SHORT).show();
            return;
        }
        String gender = ((RadioButton) findViewById(checked)).getText().toString();

        Map<String, Object> data = new HashMap<>();
        data.put("name", name);
        data.put("idNo", id);
        data.put("regNo", reg);
        data.put("gender", gender);
        data.put("course", spCourse.getSelectedItem().toString());
        data.put("department", spDept.getSelectedItem().toString());
        data.put("status", "PENDING_PAYMENT");
        data.put("registeredAt", ServerValue.TIMESTAMP); // filled in by server on sync

        DatabaseReference ref = FirebaseDatabase.getInstance()
                .getReference("students").child(id);

        // Do NOT wait for the task: offline, it only completes after the server acks.
        // The write is already queued locally, so we move on immediately.
        ref.setValue(data);

        boolean online = NetUtil.isOnline(this);
        Toast.makeText(this, online
                        ? "Saved. Syncing to server..."
                        : "Offline: saved on device, will sync when internet returns",
                Toast.LENGTH_LONG).show();

        Intent i = new Intent(this, LibraryActivity.class);
        i.putExtra("idNo", id);
        startActivity(i);
    }
}