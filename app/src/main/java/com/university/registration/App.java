package com.university.registration;

import android.app.Application;
import com.google.firebase.database.FirebaseDatabase;

public class App extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        // Must be called once, before any other database use
        FirebaseDatabase.getInstance().setPersistenceEnabled(true);
    }
}
