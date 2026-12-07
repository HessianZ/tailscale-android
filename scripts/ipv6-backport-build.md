# Tailscale 1.104.5 ARM64 IPv6 backport

The Android base is `d8673104f600c05b8c20b64d0e70951ed670236a`. The Go
replacement uses a sibling checkout from the [core backport branch][core] at
`c4061bbe41ba97f1bafd5ea2a0c41deeb6dc781a`, which applies upstream
[tailscale/tailscale#21755][patch] to `v1.104.5`. The AAR script verifies the
core commit before building.

The same-package APK uses the official 1.104.5 Android APK as its base.
The packaging step keeps its manifest, `com.tailscale.ipn` package ID, resources,
and DEX files, replaces `lib/arm64-v8a/libgojni.so`, and drops the other ABIs and
the original signing material. The APK's manifest retains the base release
version. The patched native code uses the version stamp from the backport build.

## Build and package

Install Android SDK Build Tools 36.0.0, NDK 28.2.13676358, and Python 3. Set
`ANDROID_HOME` to the SDK. The build uses the Tailscale Go toolchain pinned in
`go.toolchain.rev` through `tool/go`. For an existing copy of that toolchain,
set `TOOLCHAINDIR` to its root.

Set `BASE_APK` to the original `com.tailscale.ipn` 1.104.5 APK with version
`1.104.5-t788384763-gd8673104f` and version code `298943510`. The base used in
the original build had SHA-256
`a517f94006b90a9dbd7383221cbd05ff4acf5ea680335b9b0318e3fbf086d4c9`.

From the Android checkout, run:

```sh
./scripts/build-ipv6-backport-aar.sh
python3 scripts/repack-ipv6-backport-apk.py "$BASE_APK" \
    android/libs/libtailscale.aar tailscale-arm64-unsigned.apk

build_tools="$ANDROID_HOME/build-tools/36.0.0"
"$build_tools/zipalign" -f -P 16 4 tailscale-arm64-unsigned.apk tailscale-arm64-aligned.apk
"$build_tools/apksigner" sign --ks "$APK_KEYSTORE" \
    --out tailscale-1.104.5-pr21755-arm64.apk tailscale-arm64-aligned.apk
"$build_tools/apksigner" verify tailscale-1.104.5-pr21755-arm64.apk
"$build_tools/zipalign" -c -P 16 4 tailscale-1.104.5-pr21755-arm64.apk
"$build_tools/aapt2" dump badging tailscale-1.104.5-pr21755-arm64.apk
```

Supply your own `APK_KEYSTORE` for signing. Android in-place upgrades require a
signer compatible with the installed package. Check the package ID and ARM64 ABI
with `aapt2`. The recorded APK used this AAR-and-repack route. Gradle is used by
the upstream source build.

[core]: https://github.com/HessianZ/tailscale/tree/fix/v1.104.5-ipv6-endpoint-port
[patch]: https://github.com/tailscale/tailscale/pull/21755
