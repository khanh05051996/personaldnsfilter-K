package dnsfilter.android;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.net.VpnService;
import android.os.Build;
import android.os.PowerManager;
import android.os.StrictMode;
import android.os.SystemClock;
import android.provider.Settings;

import java.util.Locale;

import util.Logger;

public class KeepAliveHelper {

    private static final String PREFS_NAME = "dnsfilter_keepalive_prefs";
    private static final String KEY_SHOULD_RUN = "should_be_running";
    private static final String KEY_XIAOMI_SETUP_DONE = "xiaomi_setup_done";

    public static final int WATCHDOG_JOB_ID = 1001;
    public static final int RESTART_JOB_ID = 1002;
    private static final int WATCHDOG_ALARM_REQ_CODE = 2001;
    private static final int RESTART_ALARM_REQ_CODE = 2002;
    private static final long WATCHDOG_INTERVAL_MS = 30 * 60 * 1000L; // 30 minutes
    private static final long WATCHDOG_FLEX_MS = 10 * 60 * 1000L;     // 10 minutes flex

    private static SharedPreferences getPrefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static void setShouldRun(Context context, boolean shouldRun) {
        getPrefs(context).edit().putBoolean(KEY_SHOULD_RUN, shouldRun).apply();
        if (shouldRun) {
            scheduleWatchdog(context);
        } else {
            cancelWatchdog(context);
        }
    }

    public static boolean shouldRun(Context context) {
        return getPrefs(context).getBoolean(KEY_SHOULD_RUN, false);
    }

    public static boolean isXiaomiSetupDone(Context context) {
        return getPrefs(context).getBoolean(KEY_XIAOMI_SETUP_DONE, false);
    }

    public static void setXiaomiSetupDone(Context context, boolean done) {
        getPrefs(context).edit().putBoolean(KEY_XIAOMI_SETUP_DONE, done).apply();
    }

    public static boolean isXiaomiDevice() {
        String manufacturer = Build.MANUFACTURER != null ? Build.MANUFACTURER.toLowerCase(Locale.ROOT) : "";
        String brand = Build.BRAND != null ? Build.BRAND.toLowerCase(Locale.ROOT) : "";
        return manufacturer.contains("xiaomi")
                || manufacturer.contains("redmi")
                || manufacturer.contains("poco")
                || brand.contains("xiaomi")
                || brand.contains("redmi")
                || brand.contains("poco");
    }

    public static boolean isIgnoringBatteryOptimizations(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            return true;
        }
        PowerManager pm = (PowerManager) context.getApplicationContext().getSystemService(Context.POWER_SERVICE);
        return pm != null && pm.isIgnoringBatteryOptimizations(context.getPackageName());
    }

    public static void scheduleWatchdog(Context context) {
        Context appCtx = context.getApplicationContext();
        schedulePeriodicJob(appCtx);
        scheduleNextAlarmWatchdog(appCtx);
    }

    public static void scheduleNextAlarmWatchdog(Context context) {
        scheduleAlarmWatchdog(context.getApplicationContext(), WATCHDOG_INTERVAL_MS, WATCHDOG_ALARM_REQ_CODE, false);
    }

    public static void schedulePeriodicJob(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) {
            return;
        }
        try {
            JobScheduler scheduler = (JobScheduler) context.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            if (scheduler == null) return;

            JobInfo.Builder builder = new JobInfo.Builder(WATCHDOG_JOB_ID,
                    new ComponentName(context, StartServiceJobService.class))
                    .setPersisted(true);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                builder.setPeriodic(WATCHDOG_INTERVAL_MS, WATCHDOG_FLEX_MS);
            } else {
                builder.setPeriodic(WATCHDOG_INTERVAL_MS);
            }
            scheduler.schedule(builder.build());
        } catch (Exception e) {
            Logger.getLogger().logLine("Watchdog JobScheduler failed: " + e.getMessage());
        }
    }

    public static void scheduleAlarmWatchdog(Context context, long delayMs, int requestCode, boolean wakeup) {
        try {
            AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;

            Intent intent = new Intent(context, WatchdogReceiver.class);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                flags |= PendingIntent.FLAG_IMMUTABLE;
            }
            PendingIntent pi = PendingIntent.getBroadcast(context, requestCode, intent, flags);
            long triggerAt = SystemClock.elapsedRealtime() + delayMs;
            int alarmType = wakeup ? AlarmManager.ELAPSED_REALTIME_WAKEUP : AlarmManager.ELAPSED_REALTIME;

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                if (!wakeup) {
                    am.setAndAllowWhileIdle(alarmType, triggerAt, pi);
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                    am.setAndAllowWhileIdle(alarmType, triggerAt, pi);
                } else {
                    am.setExactAndAllowWhileIdle(alarmType, triggerAt, pi);
                }
            } else {
                am.set(alarmType, triggerAt, pi);
            }
        } catch (Exception e) {
            Logger.getLogger().logLine("Watchdog AlarmManager failed: " + e.getMessage());
        }
    }

    public static void scheduleImmediateRestart(Context context) {
        Context appCtx = context.getApplicationContext();
        if (!shouldRun(appCtx)) {
            return;
        }
        scheduleAlarmWatchdog(appCtx, 2000L, RESTART_ALARM_REQ_CODE, true);
        scheduleExpeditedRestartJob(appCtx);
    }

    public static void scheduleExpeditedRestartJob(Context context) {
        Context appCtx = context.getApplicationContext();
        if (!shouldRun(appCtx) || Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) {
            return;
        }
        JobScheduler scheduler = (JobScheduler) appCtx.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        if (scheduler == null) {
            return;
        }
        ComponentName component = new ComponentName(appCtx, StartServiceJobService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                // Do not combine setExpedited(true) with setMinimumLatency() or setOverrideDeadline()
                JobInfo expeditedJob = new JobInfo.Builder(RESTART_JOB_ID, component)
                        .setExpedited(true)
                        .setBackoffCriteria(15_000L, JobInfo.BACKOFF_POLICY_EXPONENTIAL)
                        .build();
                scheduler.schedule(expeditedJob);
                return;
            } catch (Exception e) {
                Logger.getLogger().logLine("Expedited restart JobScheduler failed, falling back: " + e.getMessage());
            }
        }
        try {
            JobInfo fallbackJob = new JobInfo.Builder(RESTART_JOB_ID, component)
                    .setMinimumLatency(1000L)
                    .setOverrideDeadline(3000L)
                    .setBackoffCriteria(15_000L, JobInfo.BACKOFF_POLICY_EXPONENTIAL)
                    .build();
            scheduler.schedule(fallbackJob);
        } catch (Exception e) {
            Logger.getLogger().logLine("Immediate restart JobScheduler failed: " + e.getMessage());
        }
    }

    public static void cancelWatchdog(Context context) {
        Context appCtx = context.getApplicationContext();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            try {
                JobScheduler scheduler = (JobScheduler) appCtx.getSystemService(Context.JOB_SCHEDULER_SERVICE);
                if (scheduler != null) {
                    scheduler.cancel(WATCHDOG_JOB_ID);
                    scheduler.cancel(RESTART_JOB_ID);
                }
            } catch (Exception ignored) {
            }
        }
        try {
            AlarmManager am = (AlarmManager) appCtx.getSystemService(Context.ALARM_SERVICE);
            if (am != null) {
                int flags = PendingIntent.FLAG_NO_CREATE;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    flags |= PendingIntent.FLAG_IMMUTABLE;
                }
                PendingIntent pi1 = PendingIntent.getBroadcast(appCtx, WATCHDOG_ALARM_REQ_CODE, new Intent(appCtx, WatchdogReceiver.class), flags);
                if (pi1 != null) am.cancel(pi1);
                PendingIntent pi2 = PendingIntent.getBroadcast(appCtx, RESTART_ALARM_REQ_CODE, new Intent(appCtx, WatchdogReceiver.class), flags);
                if (pi2 != null) am.cancel(pi2);
            }
        } catch (Exception ignored) {
        }
    }

    public static boolean tryStartService(Context context) {
        Context appCtx = context.getApplicationContext();
        if (DNSFilterService.SERVICE != null) {
            return true;
        }
        try {
            // Check if VPN permission is already granted (returns null if already granted)
            Intent vpnIntent = VpnService.prepare(appCtx);
            if (vpnIntent != null) {
                Logger.getLogger().logLine("Watchdog: VPN permission not granted, cannot auto-start.");
                return false;
            }
            StrictMode.setThreadPolicy(new StrictMode.ThreadPolicy.Builder().build());
            Intent serviceIntent = new Intent(appCtx, DNSFilterService.class);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                appCtx.startForegroundService(serviceIntent);
            } else {
                appCtx.startService(serviceIntent);
            }
            return true;
        } catch (Exception e) {
            Logger.getLogger().logLine("Watchdog: startForegroundService failed: " + e.getMessage());
            return false;
        }
    }

    public static void openIgnoreBatteryOptimization(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                Intent intent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                intent.setData(Uri.parse("package:" + context.getPackageName()));
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(intent);
                return;
            } catch (Exception ignored) {
            }
            try {
                Intent intent = new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(intent);
                return;
            } catch (Exception ignored) {
            }
        }
        openAppDetailsSettings(context);
    }

    public static void openXiaomiAutostart(Context context) {
        Intent[] intents = new Intent[]{
                new Intent().setComponent(new ComponentName(
                        "com.miui.securitycenter",
                        "com.miui.permcenter.autostart.AutoStartManagementActivity")),
                new Intent("miui.intent.action.OP_AUTO_START").addCategory(Intent.CATEGORY_DEFAULT)
        };
        for (Intent intent : intents) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(intent);
                return;
            } catch (Exception ignored) {
            }
        }
        openAppDetailsSettings(context);
    }

    public static void openXiaomiBatterySaver(Context context) {
        try {
            Intent intent = new Intent();
            intent.setComponent(new ComponentName(
                    "com.miui.powerkeeper",
                    "com.miui.powerkeeper.ui.HiddenAppsConfigActivity"));
            intent.putExtra("package_name", context.getPackageName());
            intent.putExtra("package_label", "personalDNSfilter");
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
            return;
        } catch (Exception ignored) {
        }
        openAppDetailsSettings(context);
    }

    public static void openVpnSettings(Context context) {
        try {
            Intent intent = new Intent(Settings.ACTION_VPN_SETTINGS);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Exception e) {
            openAppDetailsSettings(context);
        }
    }

    public static void openAppDetailsSettings(Context context) {
        try {
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            intent.setData(Uri.parse("package:" + context.getPackageName()));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Exception ignored) {
        }
    }
}
