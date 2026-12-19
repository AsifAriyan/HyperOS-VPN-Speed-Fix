# HyperOS VPN Speed Fix

**Package:** `io.github.asifariyan.hyperosvpnspeedfix`  
**Target Scope:** System UI (`com.android.systemui`)  
**Min SDK:** Android 12 (API 31)+ *(Tested on HyperOS 1.0.3, Android 13 — POCO F3)*

## What It Fixes
On Xiaomi HyperOS / MIUI, the status bar network speed meter shows **2× to 5× higher speeds** than your actual download/upload speed whenever a VPN is active.

## Why This Happens
HyperOS's `com.android.systemui.statusbar.policy.NetworkSpeedController.getTotalByte()` calculates total traffic using:
```java
TrafficStats.getTotalRxBytes() + TrafficStats.getTotalTxBytes()
```
When a VPN is enabled, `TrafficStats.getTotalRxBytes()` and `getTotalTxBytes()` sum traffic across **all** interfaces—counting both your physical interface (`wlan0` / `rmnet_data*`) and the virtual VPN tunnel interface (`tun0`). Proxy/TUN-based VPNs also route packets through both Rx and Tx paths, multiplying the displayed speed several times.

## How It Works
This LSPosed module hooks `NetworkSpeedController.getTotalByte()` in `com.android.systemui` and:
- Iterates active networks via `ConnectivityManager.getAllNetworks()`
- Skips any network with `NetworkCapabilities.TRANSPORT_VPN` (e.g., `tun0`)
- Sums `TrafficStats.getRxBytes(iface) + TrafficStats.getTxBytes(iface)` only for unique physical interfaces (`wlan0`, `rmnet_data*`, etc.)
- Falls back to the original method if reflection or interface lookup fails

## Features
- Lightweight, single-hook module with no background services and zero extra battery drain
- No system file modifications; toggleable anytime in LSPosed Manager

## Usage
1. Download `HyperOSVpnSpeedFix.apk` from [Releases](../../releases) and install it.
2. Enable **HyperOS VPN Speed Fix** in **LSPosed Manager**.
3. Ensure **System UI (`com.android.systemui`)** is checked in the module scope.
4. Reboot your device (or restart System UI).
