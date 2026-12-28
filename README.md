# L1 TUNNEL VPN — Android source (stage 1)

This project is a continuation of the original Kotlin + Jetpack Compose Android source. Existing package/namespace `com.hussein.vpn7` and Gradle project structure are retained to avoid breaking the previous build pipeline. Display name and project branding are now **L1 TUNNEL VPN**.

## Implemented in this stage
- Blue-and-white Arabic RTL-friendly Compose interface.
- Local server list storage.
- Manual server entry for `vless://`, `vmess://`, and `trojan://` share links.
- HTTPS JSON feed import for remote server-list management.
- Server selection and deletion.
- Honest connection placeholder: it explicitly reports that the Xray runtime is not yet wired, and does not pretend to connect.

## Remote server feed format
Serve this JSON from an HTTPS endpoint configured in Settings:

```json
{
  "servers": [
    {
      "id": "de-01",
      "name": "Germany 01",
      "country": "Germany",
      "uri": "vless://UUID@example.com:443?security=tls&type=ws&path=%2F#Germany-01"
    }
  ]
}
```

The endpoint is currently a read-only server-list feed. An authenticated admin panel/backend, write operations, credentials management and server health checks are separate backend work and are not included yet. Do not put admin secrets in the APK.

## Xray engine status
**Not connected yet.** The app currently stores and lists Xray-compatible share links only. A real release still needs the native Xray/libXray Android runtime, Android `VpnService`, TUN setup, socket protection, lifecycle/foreground notification, config conversion/validation and end-to-end testing on a real device. No connection, encryption, kill switch or ping feature is claimed as operational in this stage.

A current integration reference is [libxray-android](https://github.com/thebytearray/libxray-android); verify the selected release and public API before wiring it into the service.

## Build
- JDK 17
- Android SDK 35
- Android Gradle Plugin 8.7.3 / Kotlin 2.0.21
- Open in Android Studio and run Gradle Sync, then `:app:assembleDebug`.

## Identity
- Android application ID: `com.hussein.vpn7` (retained for continuity)
- App label: `L1 TUNNEL VPN`
- Version: `0.2.0` (versionCode 2)
