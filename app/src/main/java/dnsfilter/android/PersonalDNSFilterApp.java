package dnsfilter.android;

import android.app.Application;

import com.google.android.material.color.DynamicColors;

public class PersonalDNSFilterApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        DynamicColors.applyToActivitiesIfAvailable(this);
        AndroidEnvironment.initEnvironment(this);
    }
}
