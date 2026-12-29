## 构建

```bash
gradlew.bat assembleDebug
```

产物：`app/build/outputs/apk/debug/app-debug.apk`

发布版：

```bash
gradlew.bat assembleRelease
```

产物：`app/build/outputs/apk/release/app-release.apk`。签名读取项目根目录的 `keystore.properties`（`storeFile`、`storePassword`、`keyAlias`、`keyPassword`），密钥与口令都已列入 `.gitignore`，不会进仓库；没有这个文件时发布版照样编译，只是未签名。

发布版不跑 lint vital（`lint { checkReleaseBuilds false }`）：lint 自身的引擎 `intellij-core` 与 `kotlin-compiler` 约 84 MB，只能从 `dl.google.com` 取，本机网络下会超时，且 `--offline` 无法用本地副本替代。需要这项检查时，在网络允许的环境执行 `gradlew lintRelease`。

## 安装到模拟器

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.airtime.widget/.MainActivity
```