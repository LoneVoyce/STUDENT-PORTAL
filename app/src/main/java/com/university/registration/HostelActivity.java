package com.university.registration;

import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.database.FirebaseDatabase;
import java.util.HashMap;
import java.util.Map;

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
        Map<String, Object> m = new HashMap<>();
        m.put("location", spLocation.getSelectedItem().toString());
        m.put("roomType", spRoom.getSelectedItem().toString());
        m.put("sharable", ((RadioButton) findViewById(checked)).getText().toString());
        m.put("studentId", sid);

        FirebaseDatabase.getInstance().getReference("hostels").child(sid).setValue(m);

        Intent i = new Intent(this, PaymentActivity.class);
        i.putExtra("idNo", sid);
        startActivity(i);
    }
}