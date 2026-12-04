package com.university.registration;

import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;

public class HostelActivity extends AppCompatActivity {

    Spinner spLocation, spRoom;
    RadioGroup rgShare;
    EditText etStudentId;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_hostel);

        spLocation = findViewById(R.id.spLocation);
        spRoom = findViewById(R.id.spRoom);
        rgShare = findViewById(R.id.rgShare);
        etStudentId = findViewById(R.id.etStudentId);

        spLocation.setAdapter(ArrayAdapter.createFromResource(this,
                R.array.hostel_locations, android.R.layout.simple_spinner_dropdown_item));
        spRoom.setAdapter(ArrayAdapter.createFromResource(this,
                R.array.room_types, android.R.layout.simple_spinner_dropdown_item));

        String id = getIntent().getStringExtra("idNo");
        if (id != null) etStudentId.setText(id);

        findViewById(R.id.btnNext).setOnClickListener(v -> save());
    }

    private void save() {
        String sid = etStudentId.getText().toString().trim();
        int checked = rgShare.getCheckedRadioButtonId();
        if (sid.isEmpty() || checked == -1) {
            Toast.makeText(this, "Student ID and sharing option required", Toast.LENGTH_SHORT).show();
            return;
        }

        String location = spLocation.getSelectedItem().toString();
        String roomType = spRoom.getSelectedItem().toString();
        String sharable = ((RadioButton) findViewById(checked)).getText().toString();

        // 1. Save to the local SQLite database first (works offline)
        DatabaseHelper db = DatabaseHelper.get(this);
        db.saveHostel(sid, location, roomType, sharable);

        // 2. Push to Firebase (queued by Firebase if offline)
        db.syncPending();

        Intent i = new Intent(this, PaymentActivity.class);
        i.putExtra("idNo", sid);
        startActivity(i);
    }
}