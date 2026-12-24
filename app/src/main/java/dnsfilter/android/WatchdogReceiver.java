package dnsfilter.android;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import util.Logger;

public class WatchdogReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        Context appCtx = context.getApplicationContext();
        AndroidEnvironment.initEnvironment(appCtx);

        if (!KeepAliveHelper.shouldRun(appCtx)) {
            KeepAliveHelper.cancelWatchdog(appCtx);
            return;
        }

        if (DNSFilterService.SERVICE == null) {
            Logger.getLogger().logLine("WatchdogReceiver: DNSFilterService not running, attempting restart...");
            boolean started = KeepAliveHelper.tryStartService(appCtx);
            if (!started) {
                KeepAliveHelper.scheduleExpeditedRestartJob(appCtx);
            }
        }

        // Re-schedule next periodic watchdog alarm without resetting JobScheduler cadence
        KeepAliveHelper.scheduleNextAlarmWatchdog(appCtx);
    }
}
