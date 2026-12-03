package dnsfilter.android;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.util.TypedValue;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class XiaomiSetupDialog {

    private static AlertDialog currentDialog = null;
    private static TextView batteryStatusView = null;
    private static Button doneButton = null;

    public static void showOrRefreshIfNeeded(final Activity activity) {
        if (activity == null || activity.isFinishing()) {
            return;
        }
        if (KeepAliveHelper.isXiaomiSetupDone(activity)) {
            return;
        }

        // Show on Xiaomi devices, or on any device where battery optimization is still active
        if (!KeepAliveHelper.isXiaomiDevice() && KeepAliveHelper.isIgnoringBatteryOptimizations(activity)) {
            KeepAliveHelper.setXiaomiSetupDone(activity, true);
            return;
        }

        if (currentDialog != null && currentDialog.isShowing()) {
            refreshStatus(activity);
            return;
        }

        showDialog(activity);
    }

    public static void dismissIfShowing() {
        if (currentDialog != null && currentDialog.isShowing()) {
            try {
                currentDialog.dismiss();
            } catch (Exception ignored) {
            }
        }
        currentDialog = null;
        batteryStatusView = null;
        doneButton = null;
    }

    private static boolean isDarkTheme(Activity activity) {
        int nightModeFlags = activity.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return nightModeFlags == Configuration.UI_MODE_NIGHT_YES;
    }

    private static void refreshStatus(Activity activity) {
        if (batteryStatusView != null) {
            boolean ignored = KeepAliveHelper.isIgnoringBatteryOptimizations(activity);
            boolean dark = isDarkTheme(activity);
            if (ignored) {
                batteryStatusView.setText("Trạng thái: Đã tắt tối ưu pin (OK)");
                batteryStatusView.setTextColor(Color.parseColor(dark ? "#66BB6A" : "#2E7D32"));
            } else {
                batteryStatusView.setText("Trạng thái: Chưa tắt tối ưu pin (Bắt buộc)");
                batteryStatusView.setTextColor(Color.parseColor(dark ? "#EF5350" : "#C62828"));
            }
        }
    }

    private static void showDialog(final Activity activity) {
        boolean dark = isDarkTheme(activity);
        int primaryTextColor = Color.parseColor(dark ? "#F5F5F5" : "#212121");
        int secondaryTextColor = Color.parseColor(dark ? "#D0D0D0" : "#555555");

        int pad = dp(activity, 16);
        int gap = dp(activity, 12);

        ScrollView scrollView = new ScrollView(activity);
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        scrollView.addView(root);

        TextView intro = new TextView(activity);
        intro.setText("Để personalDNSfilter không bị HyperOS / Xiaomi tự tắt ngầm, vui lòng hoàn tất các bước sau:");
        intro.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        intro.setTextColor(primaryTextColor);
        root.addView(intro);

        // Step 1: Android Ignore Battery Optimizations
        addStepHeader(activity, root, "1. Tắt tối ưu pin Android (Bắt buộc)", gap, primaryTextColor);
        batteryStatusView = new TextView(activity);
        batteryStatusView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        batteryStatusView.setTypeface(null, Typeface.BOLD);
        root.addView(batteryStatusView);

        Button btnBatteryOpt = new Button(activity);
        btnBatteryOpt.setText("Cấp quyền bỏ qua tối ưu pin");
        btnBatteryOpt.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                KeepAliveHelper.openIgnoreBatteryOptimization(activity);
            }
        });
        root.addView(btnBatteryOpt);

        if (KeepAliveHelper.isXiaomiDevice()) {
            // Step 2: Xiaomi Autostart
            addStepHeader(activity, root, "2. Bật Tự khởi chạy (Autostart)", gap, primaryTextColor);
            TextView autoDesc = new TextView(activity);
            autoDesc.setText("Cho phép personalDNSfilter tự khởi chạy trong nền.");
            autoDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            autoDesc.setTextColor(secondaryTextColor);
            root.addView(autoDesc);

            Button btnAutostart = new Button(activity);
            btnAutostart.setText("Mở cài đặt Tự khởi chạy");
            btnAutostart.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    KeepAliveHelper.openXiaomiAutostart(activity);
                }
            });
            root.addView(btnAutostart);

            // Step 3: Xiaomi Battery Saver -> No restrictions
            addStepHeader(activity, root, "3. Tiết kiệm pin Xiaomi -> Không hạn chế", gap, primaryTextColor);
            TextView miuiBatDesc = new TextView(activity);
            miuiBatDesc.setText("Chọn 'Không hạn chế' (No restrictions) cho personalDNSfilter.");
            miuiBatDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            miuiBatDesc.setTextColor(secondaryTextColor);
            root.addView(miuiBatDesc);

            Button btnMiuiBat = new Button(activity);
            btnMiuiBat.setText("Mở cài đặt Pin Xiaomi");
            btnMiuiBat.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    KeepAliveHelper.openXiaomiBatterySaver(activity);
                }
            });
            root.addView(btnMiuiBat);
        }

        // Step 4: Always-on VPN
        addStepHeader(activity, root, "4. Bật VPN luôn bật (Always-on VPN)", gap, primaryTextColor);
        TextView vpnDesc = new TextView(activity);
        vpnDesc.setText("Bấm biểu tượng bánh răng cạnh personalDNSfilter và bật 'VPN luôn bật' để hệ thống tự giữ sống VPN.");
        vpnDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        vpnDesc.setTextColor(secondaryTextColor);
        root.addView(vpnDesc);

        Button btnVpn = new Button(activity);
        btnVpn.setText("Mở cài đặt VPN hệ thống");
        btnVpn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                KeepAliveHelper.openVpnSettings(activity);
            }
        });
        root.addView(btnVpn);

        refreshStatus(activity);

        AlertDialog.Builder builder;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
            int dialogTheme = dark
                    ? android.R.style.Theme_DeviceDefault_Dialog_Alert
                    : android.R.style.Theme_DeviceDefault_Light_Dialog_Alert;
            builder = new AlertDialog.Builder(activity, dialogTheme);
        } else {
            builder = new AlertDialog.Builder(activity);
        }

        builder.setTitle("Thiết lập chống tắt ngầm (HyperOS)")
                .setView(scrollView)
                .setCancelable(false)
                .setPositiveButton("Tôi đã thiết lập xong", null);

        currentDialog = builder.create();
        currentDialog.show();

        doneButton = currentDialog.getButton(AlertDialog.BUTTON_POSITIVE);
        if (doneButton != null) {
            doneButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    KeepAliveHelper.setXiaomiSetupDone(activity, true);
                    dismissIfShowing();
                }
            });
        }
    }

    private static void addStepHeader(Activity activity, LinearLayout parent, String text, int topMargin, int textColor) {
        TextView tv = new TextView(activity);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(textColor);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = topMargin;
        tv.setLayoutParams(lp);
        parent.addView(tv);
    }

    private static int dp(Activity activity, int dp) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, activity.getResources().getDisplayMetrics());
    }
}
