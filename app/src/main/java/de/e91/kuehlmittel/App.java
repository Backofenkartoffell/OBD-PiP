package de.e91.kuehlmittel;

import android.app.Application;

/** Loads the app language before any screen, service or receiver starts. */
public class App extends Application {
    @Override public void onCreate() {
        super.onCreate();
        T.init(this);
    }
}
