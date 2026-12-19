package io.github.asifariyan.hyperosvpnspeedfix;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.TrafficStats;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodReplacement;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class SpeedFixHook implements IXposedHookLoadPackage {
    private static volatile Method sGetRxBytes;
    private static volatile Method sGetTxBytes;
    private static volatile boolean sReflectInit = false;

    private static void initReflect() {
        if (sReflectInit) return;
        sReflectInit = true;
        try {
            sGetRxBytes = TrafficStats.class.getMethod("getRxBytes", String.class);
            sGetTxBytes = TrafficStats.class.getMethod("getTxBytes", String.class);
        } catch (Throwable t) {
            XposedBridge.log("HyperOSVpnSpeedFix: reflection init failed: " + t);
        }
    }

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (!"com.android.systemui".equals(lpparam.packageName)) return;

        try {
            XposedHelpers.findAndHookMethod(
                "com.android.systemui.statusbar.policy.NetworkSpeedController",
                lpparam.classLoader,
                "getTotalByte",
                new XC_MethodReplacement() {
                    @Override
                    protected Object replaceHookedMethod(MethodHookParam param) throws Throwable {
                        initReflect();
                        if (sGetRxBytes == null || sGetTxBytes == null) {
                            return XposedBridge.invokeOriginalMethod(param.method, param.thisObject, param.args);
                        }
                        try {
                            Context ctx = (Context) XposedHelpers.getObjectField(param.thisObject, "mContext");
                            if (ctx == null) {
                                return XposedBridge.invokeOriginalMethod(param.method, param.thisObject, param.args);
                            }
                            ConnectivityManager cm = (ConnectivityManager) ctx.getSystemService(Context.CONNECTIVITY_SERVICE);
                            if (cm == null) {
                                return XposedBridge.invokeOriginalMethod(param.method, param.thisObject, param.args);
                            }
                            Network[] networks = cm.getAllNetworks();
                            if (networks == null || networks.length == 0) {
                                return 0L;
                            }
                            Set<String> seenIfaces = new HashSet<>();
                            long total = 0L;
                            boolean countedAny = false;
                            for (Network net : networks) {
                                if (net == null) continue;
                                NetworkCapabilities nc = cm.getNetworkCapabilities(net);
                                if (nc == null || nc.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
                                    continue;
                                }
                                LinkProperties lp = cm.getLinkProperties(net);
                                if (lp == null) continue;
                                String iface = lp.getInterfaceName();
                                if (iface == null || iface.isEmpty() || !seenIfaces.add(iface)) {
                                    continue;
                                }
                                long rx = (Long) sGetRxBytes.invoke(null, iface);
                                long tx = (Long) sGetTxBytes.invoke(null, iface);
                                if (rx >= 0 && tx >= 0) {
                                    total += rx + tx;
                                    countedAny = true;
                                }
                            }
                            if (countedAny) {
                                return total;
                            }
                            return 0L;
                        } catch (Throwable t) {
                            return XposedBridge.invokeOriginalMethod(param.method, param.thisObject, param.args);
                        }
                    }
                }
            );
            XposedBridge.log("HyperOSVpnSpeedFix: hooked NetworkSpeedController.getTotalByte()");
        } catch (Throwable t) {
            XposedBridge.log("HyperOSVpnSpeedFix: hook failed: " + t);
        }
    }
}
