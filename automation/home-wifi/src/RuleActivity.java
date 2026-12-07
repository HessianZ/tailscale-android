package me.hessian.homewifi;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class RuleActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setTitle("家庭 Wi-Fi 规则");
    }

    @Override
    protected void onResume() {
        super.onResume();
        showRule();
    }

    private void showRule() {
        boolean enabled = RuleService.enabled(this);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int padding = Math.round(24 * getResources().getDisplayMetrics().density);
        layout.setPadding(padding, padding * 2, padding, padding);
        TextView description = new TextView(this);
        description.setTextSize(18);
        description.setText("连接 momo 时关闭 Tailscale，离开时开启。"
                + "\n精确位置权限仅用于读取 Wi-Fi 名称，请设为「始终允许」。"
                + "\n\n规则" + (enabled ? "已启用" : "已暂停"));
        layout.addView(description);
        Button toggle = new Button(this);
        toggle.setText(enabled ? "暂停规则" : "启用规则");
        toggle.setOnClickListener(view -> toggleRule(enabled));
        layout.addView(toggle, ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        setContentView(layout);
    }

    private void toggleRule(boolean enabled) {
        Intent service = new Intent(this, RuleService.class);
        if (enabled) {
            RuleService.setEnabled(this, false);
            stopService(service);
        } else if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION}, 1);
        } else if (!RuleService.canReadSsidInBackground(this)) {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", getPackageName(), null)));
        } else if (!getSystemService(LocationManager.class).isLocationEnabled()) {
            startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
        } else {
            RuleService.setEnabled(this, true);
            startForegroundService(service);
        }
        showRule();
    }
}
