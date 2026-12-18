package com.wfdtest.app;

import android.content.Context;
import android.content.ContextWrapper;
import android.net.wifi.p2p.WifiP2pManager;
import android.net.wifi.p2p.WifiP2pWfdInfo;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.util.Log;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Runs as a Shizuku UserService with the receiver's privileged identity (shell or root).
 * CONFIGURE_WIFI_DISPLAY is checked by calling UID, but WifiP2pManager also
 * checks that the caller's package name belongs to that uid - hence the ShellContext wrapper below.
 */
public class WfdUserService extends IWfdPrivileged.Stub {

    private static final String TAG = "WfdUserService";
    private final Context context;
    private HandlerThread wifiThread;

    /** Confirmed necessary again here (same finding as the app's very first probes, back when it
     * ran as a raw app_process): WifiP2pManager.initialize() checks that the calling package
     * genuinely belongs to the calling uid, and uid 2000's real package is com.android.shell, not
     * whatever this app is named - without this, WifiP2pService logs "Package com.wfdtest.app
     * does not belong to 2000" and silently refuses to set up the P2P interface. */
    private static class ShellContext extends ContextWrapper {
        ShellContext(Context base) {
            super(base);
        }

        @Override public String getPackageName() { return "com.android.shell"; }
        @Override public String getOpPackageName() { return "com.android.shell"; }
        @Override public String getAttributionTag() { return null; }

        @Override public android.content.AttributionSource getAttributionSource() {
            return android.content.AttributionSource.myAttributionSource();
        }
    }

    /** Required no-arg constructor (Shizuku falls back to this on older API levels). */
    public WfdUserService() {
        this.context = null;
        Log.i(TAG, "constructor (no context)");
    }

    /** Preferred constructor, Shizuku API v13+: context is created via createPackageContextAsUser,
     * already running with this process's own (shell) identity. (Would need @Keep if minification
     * were ever enabled, since R8 can't see this constructor is invoked via reflection.) */
    public WfdUserService(Context context) {
        this.context = context != null ? new ShellContext(context) : null;
        Log.i(TAG, "constructor with context: " + context);
    }

    @Override
    public void destroy() {
        Log.i(TAG, "destroy");
        System.exit(0);
    }

    @Override public String[] peerAddresses(String interfaceName) {
        try {
            return PeerAddresses.fromArp(java.nio.file.Files.readAllLines(
                    java.nio.file.Paths.get("/proc/net/arp")), interfaceName).toArray(new String[0]);
        } catch (Exception e) {
            Log.w(TAG, "ARP neighbors unavailable: " + e);
            return new String[0];
        }
    }

    @Override
    public boolean advertiseSink(String deviceName, int controlPort) {
        if (context == null) {
            Log.e(TAG, "no context available (pre-v13 Shizuku?)");
            return false;
        }
        try {
            if (wifiThread == null) {
                wifiThread = new HandlerThread("wfd-privileged-wifi");
                wifiThread.start();
            }
            Looper looper = wifiThread.getLooper();
            WifiP2pManager mgr = (WifiP2pManager) context.getSystemService(Context.WIFI_P2P_SERVICE);
            if (mgr == null) {
                Log.e(TAG, "no WifiP2pManager");
                return false;
            }
            WifiP2pManager.Channel ch = mgr.initialize(context, looper, null);
            if (ch == null) {
                Log.e(TAG, "channel init failed");
                return false;
            }

            WifiP2pWfdInfo wfd = new WifiP2pWfdInfo();
            wfd.setEnabled(true);
            wfd.setDeviceType(1); // WFD_SOURCE_OR_PRIMARY_SINK
            wfd.setSessionAvailable(true);
            wfd.setControlPort(controlPort);
            wfd.setMaxThroughput(50);

            WifiP2pManager.ActionListener noop = new WifiP2pManager.ActionListener() {
                @Override public void onSuccess() {
                    Log.i(TAG, "action success");
                }
                @Override public void onFailure(int reason) {
                    Log.w(TAG, "action failed, reason=" + reason);
                }
            };
            if (!awaitAction("setWfdInfo", listener -> mgr.setWfdInfo(ch, wfd, listener))) {
                return false;
            }
            try {
                java.lang.reflect.Method setName = WifiP2pManager.class.getMethod(
                        "setDeviceName", WifiP2pManager.Channel.class, String.class,
                        WifiP2pManager.ActionListener.class);
                setName.invoke(mgr, ch, deviceName, noop);
            } catch (Throwable t) {
                Log.w(TAG, "setDeviceName not available: " + t);
            }

            try {
                java.lang.reflect.Method m = WifiP2pManager.class.getMethod("setMiracastMode", int.class);
                m.invoke(mgr, 2); // sink
            } catch (Throwable t) {
                Log.w(TAG, "setMiracastMode not available: " + t);
            }

            // On HY300 Android 12, startListening also checks NETWORK_SETTINGS. Run it through
            // the root Shizuku service, with a live Looper to receive its actual result.
            if (ReceiverDevice.isHy300(Build.DEVICE)) {
                if (!awaitAction("startListening (privileged)",
                        listener -> mgr.startListening(ch, listener))) return false;
                Handler wifiHandler = new Handler(looper);
                wifiHandler.postDelayed(new Runnable() {
                    @Override public void run() {
                        mgr.startListening(ch, noop);
                        wifiHandler.postDelayed(this, 90_000);
                    }
                }, 90_000);
            }

            Log.i(TAG, "advertiseSink done: " + deviceName + " port=" + controlPort);
            return true;
        } catch (Throwable t) {
            Log.e(TAG, "advertiseSink failed", t);
            return false;
        }
    }

    private static boolean awaitAction(String name,
            java.util.function.Consumer<WifiP2pManager.ActionListener> action) throws InterruptedException {
        CountDownLatch completed = new CountDownLatch(1);
        AtomicBoolean success = new AtomicBoolean();
        action.accept(new WifiP2pManager.ActionListener() {
            @Override public void onSuccess() {
                Log.i(TAG, name + " -> success");
                success.set(true);
                completed.countDown();
            }

            @Override public void onFailure(int reason) {
                Log.w(TAG, name + " -> FAILED reason=" + reason);
                completed.countDown();
            }
        });
        if (!completed.await(5, TimeUnit.SECONDS)) {
            Log.w(TAG, name + " timed out");
            return false;
        }
        return success.get();
    }
}
