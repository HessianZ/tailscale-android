# 平板家庭 Wi-Fi 规则

「家庭 Wi-Fi 规则」是独立的 Android 应用，包名为 `me.hessian.homewifi`。启用后，主 Wi-Fi 的 SSID 精确匹配 `momo` 时请求 Tailscale 关闭。在其他 Wi-Fi、SSID 不可读取或 Wi-Fi 断开时请求开启。如果开启时没有外网，物理网络获得互联网验证时会再请求一次。应用维护本地开关，通过现有 Tailscale 的 `IPNReceiver` 发送命令。

规则监听物理网络和 Wi-Fi 状态，合并两秒内的切换事件。VPN 自身启停不作为网络切换依据。Android 把 Wi-Fi 名称视为位置敏感数据。应用需要开启系统定位，允许精确位置并设为「始终允许」。规则仅读取 Wi-Fi 名称，不读取位置坐标。允许通知后，可以在通知栏查看规则并打开其设置。

启用状态保存在应用内。规则使用前台服务，并在系统发送开机完成通知或应用更新后恢复。Android 可能在首次解锁后发送开机完成通知。如果系统限制应用后台运行或手动强行停止应用，打开「家庭 Wi-Fi 规则」，暂停后再启用即可恢复。

## 暂停与撤销

打开「家庭 Wi-Fi 规则」并选择「暂停规则」。Tailscale 恢复手动控制，暂停时保留当时的 VPN 状态。需要彻底撤销时，从 Android 应用设置卸载「家庭 Wi-Fi 规则」。

## 构建

在本目录运行构建脚本。需要 JDK 17 或更新版本、`zip`、Android SDK Platform 36 和 Build Tools 36.0.0。脚本从 `ANDROID_HOME` 查找 SDK，未设置时使用 macOS 默认路径 `$HOME/Library/Android/sdk`。

覆盖安装需要使用现有规则 APK 的签名密钥。首次安装可用 `keytool -genkeypair` 创建独立的 PKCS#12 密钥库。将密钥库和口令文件保存在仓库外，口令文件的首行为密钥库口令。

```sh
export RULE_KEYSTORE=/path/to/signing.p12
export RULE_KEYSTORE_PASSWORD_FILE=/path/to/password-file
./build.sh
```

输出为 `build/home-wifi-rule.apk`。运行需要 Android 13 或更新版本，以及包名为 `com.tailscale.ipn`、支持 `CONNECT_VPN` 和 `DISCONNECT_VPN` 广播的 Tailscale。首次使用 Tailscale 时需在系统提示中授权 VPN 连接。
