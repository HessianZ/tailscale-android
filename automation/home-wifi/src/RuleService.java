package me.hessian.homewifi;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.net.wifi.SupplicantState;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

public final class RuleService extends Service {
    private static final String TAG = "HomeWifiRule";
    private static final String CHANNEL = "home_wifi";
    private static final String TAILSCALE = "com.tailscale.ipn";
    private static final int NOTIFICATION_ID = 1;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable evaluate = this::applyRule;
    private final ConnectivityManager.NetworkCallback physicalNetwork =
            new ConnectivityManager.NetworkCallback() {
                @Override
                public void onCapabilitiesChanged(Network network, NetworkCapabilities caps) {
                    scheduleEvaluation();
                }

                @Override
                public void onLost(Network network) {
                    scheduleEvaluation();
                }
            };
    private final BroadcastReceiver wifiState = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            scheduleEvaluation();
        }
    };

    private ConnectivityManager connectivity;
    private NotificationManager notifications;
    private WifiManager wifi;
    private Boolean lastHome;
    private boolean lastOnline;

    static boolean enabled(Context context) {
        return context.getSharedPreferences("rule", MODE_PRIVATE).getBoolean("enabled", false);
    }

    static void setEnabled(Context context, boolean enabled) {
        context.getSharedPreferences("rule", MODE_PRIVATE).edit().putBoolean("enabled", enabled).apply();
    }

    static boolean canReadSsidInBackground(Context context) {
        return context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                && context.checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        connectivity = getSystemService(ConnectivityManager.class);
        wifi = getSystemService(WifiManager.class);
        notifications = getSystemService(NotificationManager.class);
        notifications.createNotificationChannel(new NotificationChannel(
                CHANNEL, "家庭 Wi-Fi 规则", NotificationManager.IMPORTANCE_LOW));
        startForeground(NOTIFICATION_ID, notification("正在检查 Wi-Fi"));

        NetworkRequest request = new NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
                .build();
        connectivity.registerNetworkCallback(request, physicalNetwork, handler);
        IntentFilter filter = new IntentFilter(WifiManager.NETWORK_STATE_CHANGED_ACTION);
        filter.addAction(WifiManager.WIFI_STATE_CHANGED_ACTION);
        // These protected system broadcasts can originate from a different UID.
        registerReceiver(wifiState, filter, Context.RECEIVER_EXPORTED);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (!enabled(this)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        scheduleEvaluation();
        return START_STICKY;
    }

    private void scheduleEvaluation() {
        handler.removeCallbacks(evaluate);
        handler.postDelayed(evaluate, 2000);
    }

    @SuppressWarnings("deprecation")
    private void applyRule() {
        // The platform still exposes the primary Wi-Fi here, including when a VPN is the default.
        // Unlike a VPN callback, this also distinguishes momo without internet from no Wi-Fi.
        WifiInfo info = wifi.getConnectionInfo();
        boolean home = wifi.isWifiEnabled() && info != null
                && info.getSupplicantState() == SupplicantState.COMPLETED
                && "\"momo\"".equals(info.getSSID());
        boolean online = false;
        for (Network network : connectivity.getAllNetworks()) {
            NetworkCapabilities caps = connectivity.getNetworkCapabilities(network);
            if (caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
                    && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) {
                online = true;
                break;
            }
        }

        // If we requested a start offline, request it again once an internet link is validated.
        if (lastHome == null || lastHome != home || (!home && online && !lastOnline)) {
            String action = home ? "DISCONNECT_VPN" : "CONNECT_VPN";
            sendBroadcast(new Intent(TAILSCALE + "." + action)
                    .setComponent(new ComponentName(TAILSCALE, TAILSCALE + ".IPNReceiver")));
            Log.i(TAG, action + " home=" + home + " validatedPhysicalLink=" + online);
            notifications.notify(NOTIFICATION_ID, notification(
                    home ? "已连接 momo，Tailscale 设为关闭" : "已离开 momo，Tailscale 设为开启"));
        }
        lastHome = home;
        lastOnline = online;
    }

    private Notification notification(String text) {
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, RuleActivity.class),
                PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_menu_compass)
                .setContentTitle("家庭 Wi-Fi 规则")
                .setContentText(text)
                .setContentIntent(open)
                .setOngoing(true)
                .build();
    }

    @Override
    public void onDestroy() {
        connectivity.unregisterNetworkCallback(physicalNetwork);
        unregisterReceiver(wifiState);
        handler.removeCallbacks(evaluate);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
