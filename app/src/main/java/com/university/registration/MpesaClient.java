package com.university.registration;

import android.util.Base64;
import okhttp3.*;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MpesaClient {

    // ---- FILL THESE IN ----
    static final String CONSUMER_KEY = "q9k9kJBphAOTzofHMOCbJ2BmgNP0Jdzqt0u2nmrA2BnUCJoW";
    static final String CONSUMER_SECRET = "ZRvoUsVLNoGsEiDfwo6vYXafT5E03jr3ik6xnqGeMffJkGxXDEixPG39AOnSKZGq";
    static final String SHORTCODE = "174379";           // sandbox
    static final String PASSKEY = "bfb279f9aa9bdbcf158e97dd71a467cd2e0c893059b10f78e6b72ada1ed2c919"; // from Daraja simulator page
    // A callback URL is mandatory in the request. We confirm by polling instead,
    // so any valid https URL works for the demo.
    static final String CALLBACK_URL = "https://example.com/mpesa/callback";
    static final String BASE = "https://sandbox.safaricom.co.ke"; // use https://api.safaricom.co.ke for live
    // -----------------------

    static final MediaType JSON = MediaType.get("application/json");
    private final OkHttpClient http = new OkHttpClient();

    /** All methods below are blocking: call them from a background thread. */

    public String getToken() throws Exception {
        String creds = Base64.encodeToString(
                (CONSUMER_KEY + ":" + CONSUMER_SECRET).getBytes(), Base64.NO_WRAP);
        Request r = new Request.Builder()
                .url(BASE + "/oauth/v1/generate?grant_type=client_credentials")
                .header("Authorization", "Basic " + creds)
                .build();
        try (Response res = http.newCall(r).execute()) {
            return new JSONObject(res.body().string()).getString("access_token");
        }
    }

    private String timestamp() {
        return new SimpleDateFormat("yyyyMMddHHmmss", Locale.US).format(new Date());
    }

    private String password(String ts) {
        return Base64.encodeToString((SHORTCODE + PASSKEY + ts).getBytes(), Base64.NO_WRAP);
    }

    /** Sends the prompt to the phone. Returns the CheckoutRequestID. */
    public String stkPush(String token, String phone, int amount, String accountRef)
            throws Exception {
        String ts = timestamp();
        JSONObject body = new JSONObject()
                .put("BusinessShortCode", SHORTCODE)
                .put("Password", password(ts))
                .put("Timestamp", ts)
                .put("TransactionType", "CustomerPayBillOnline")
                .put("Amount", amount)
                .put("PartyA", phone)          // format 2547XXXXXXXX
                .put("PartyB", SHORTCODE)
                .put("PhoneNumber", phone)
                .put("CallBackURL", CALLBACK_URL)
                .put("AccountReference", accountRef)
                .put("TransactionDesc", "University registration fees");

        Request r = new Request.Builder()
                .url(BASE + "/mpesa/stkpush/v1/processrequest")
                .header("Authorization", "Bearer " + token)
                .post(RequestBody.create(body.toString(), JSON))
                .build();
        try (Response res = http.newCall(r).execute()) {
            JSONObject j = new JSONObject(res.body().string());
            if (!"0".equals(j.optString("ResponseCode"))) {
                throw new Exception(j.optString("errorMessage",
                        j.optString("ResponseDescription", "STK push failed")));
            }
            return j.getString("CheckoutRequestID");
        }
    }

    /**
     * Asks Safaricom what happened to the prompt.
     * Returns "0" if paid, another ResultCode if failed/cancelled (e.g. 1032 = cancelled),
     * or null if the customer has not responded yet.
     */
    public String queryResult(String token, String checkoutId) throws Exception {
        String ts = timestamp();
        JSONObject body = new JSONObject()
                .put("BusinessShortCode", SHORTCODE)
                .put("Password", password(ts))
                .put("Timestamp", ts)
                .put("CheckoutRequestID", checkoutId);

        Request r = new Request.Builder()
                .url(BASE + "/mpesa/stkpushquery/v1/query")
                .header("Authorization", "Bearer " + token)
                .post(RequestBody.create(body.toString(), JSON))
                .build();
        try (Response res = http.newCall(r).execute()) {
            JSONObject j = new JSONObject(res.body().string());
            // While still processing, Daraja returns an error object with no ResultCode
            return j.has("ResultCode") ? j.getString("ResultCode") : null;
        }
    }
}