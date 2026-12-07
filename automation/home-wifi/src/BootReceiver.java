package me.hessian.homewifi;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public final class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (RuleService.enabled(context) && RuleService.canReadSsidInBackground(context)) {
            context.startForegroundService(new Intent(context, RuleService.class));
        }
    }
}
