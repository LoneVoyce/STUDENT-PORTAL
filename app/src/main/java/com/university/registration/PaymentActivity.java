package com.university.registration;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;

public class PaymentActivity extends AppCompatActivity {

    EditText etPhone, etAmount;
    Button btnPay;
    TextView tvStatus;
    String idNo;
    final Handler ui = new Handler(Looper.getMainLooper());
    final MpesaClient mpesa = new MpesaClient();

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_payment);

        idNo = getIntent().getStringExtra("idNo");
        etPhone = findViewById(R.id.etPhone);
        etAmount = findViewById(R.id.etAmount);
        btnPay = findViewById(R.id.btnPay);
        tvStatus = findViewById(R.id.tvStatus);

        btnPay.setOnClickListener(v -> startPayment());
    }

    private void startPayment() {
        String phone = etPhone.getText().toString().trim();
        String amtStr = etAmount.getText().toString().trim();

        if (!phone.matches("254[17]\\d{8}")) {
            Toast.makeText(this, "Phone must look like 2547XXXXXXXX", Toast.LENGTH_SHORT).show();
            return;
        }
        if (amtStr.isEmpty() || Integer.parseInt(amtStr) < 1) {
            Toast.makeText(this, "Enter an amount (e.g. 1)", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!NetUtil.isOnline(this)) {
            tvStatus.setText("No internet. Your details are saved on this phone; "
                    + "reconnect to pay and complete registration.");
            return;
        }

        int amount = Integer.parseInt(amtStr);
        btnPay.setEnabled(false);
        tvStatus.setText("Sending M-PESA prompt to your phone...");

        new Thread(() -> {
            try {
                String token = mpesa.getToken();
                String checkoutId = mpesa.stkPush(token, phone, amount, idNo);
                ui.post(() -> tvStatus.setText(
                        "Enter your M-PESA PIN on the prompt, then wait..."));

                // Poll up to ~2 minutes
                for (int i = 0; i < 24; i++) {
                    Thread.sleep(5000);
                    String code = mpesa.queryResult(token, checkoutId);
                    if (code == null) continue;       // not answered yet
                    if (code.equals("0")) {
                        onPaid(phone, amount, checkoutId);
                    } else {
                        fail("Payment not completed (code " + code + ")");
                    }
                    return;
                }
                fail("Timed out waiting for payment");
            } catch (Exception e) {
                fail("Error: " + e.getMessage());
            }
        }).start();
    }

    private void onPaid(String phone, int amount, String checkoutId) {
        DatabaseHelper db = DatabaseHelper.get(this);

        // Save payment locally, then confirm the registration.
        // Registration is confirmed ONLY here, after payment succeeds.
        db.savePayment(idNo, phone, amount, checkoutId, "SUCCESS");
        db.updateStudentStatus(idNo, "CONFIRMED");

        // Push both changes to Firebase
        db.syncPending();

        ui.post(() -> {
            tvStatus.setText("Payment received. Registration CONFIRMED!");
            Toast.makeText(this, "Registration confirmed", Toast.LENGTH_LONG).show();
        });
    }

    private void fail(String msg) {
        ui.post(() -> {
            tvStatus.setText(msg);
            btnPay.setEnabled(true);
        });
    }
}