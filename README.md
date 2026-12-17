# WebGPU Probe

A one-screen Android check for a single question: does WebGPU work inside the WebView on this phone?
It reads the graphics adapter, runs one real compute pass, and says plainly when WebGPU is missing.
No account, no network permission, no ads, nothing beyond the APK.

<img width="390" height="866" alt="The probe screen: a green panel saying WebGPU works, then the adapter, the feature count, a compute pass that returned 8, and the time it took" src="docs/screenshots/01-probe.png">

That capture is the probe page run in a desktop browser, where the GPU is a software one. On the
phone the first rows also show that phone's own Android build and WebView version.

**Status: experimental.** This is a probe for the offline generator that comes next, not an app. It
answers one question and stops.

## What it checks

- **The phone and its WebView.** Manufacturer, model, Android version, and the WebView package and
  version actually installed. An old WebView is the most likely reason WebGPU is missing.
- **`navigator.gpu`.** Whether the page sees a WebGPU object at all.
- **`requestAdapter()`.** First with `high-performance`, then with no options, and what came back.
- **The adapter.** Vendor, architecture, device and description, the number of features, and the
  largest buffer it will make.
- **A real compute pass.** It writes 4.0 into a GPU buffer, doubles it with a WGSL shader, reads the
  result back and times it. A card that only reports itself is not the same as a card that works.
- **WebGL2** for comparison, since WebGL2 has worked in WebView for years.
- **A watchdog.** If nothing answers in 12 seconds the screen says so, because a hang is a result
  too.

## Reading the result

Four answers, and each one leads somewhere different:

| Screen | Meaning |
| --- | --- |
| **WebGPU شغال** | The adapter works and ran the compute pass. The generator can be built on it. |
| **WebGPU موجود بس مفيش كارت** | The browser knows WebGPU but `requestAdapter()` returned null: unsupported or blocklisted GPU, or web graphics turned off. |
| **WebGPU موجود بس الاختبار فشل** | An adapter was found but the device or the compute pass failed. |
| **WebGPU مش موجود** | No `navigator.gpu` at all, usually an old WebView. Update Android System WebView (or Chrome) and try again. |

The button at the bottom copies the whole report, so the numbers can be pasted into a chat instead of
photographed.

## What it cannot do

- It does not generate, render or save anything. It is a check, not a tool.
- It keeps no history: one reading per launch.
- It has no internet permission, so it cannot update itself or fetch a model.

## Install

Download `WebGPU-Probe.apk` from the latest release and open it from Downloads. Android 10 or later.
It installs beside other apps and needs no permissions.

## Build

The whole app is one local page in a WebView shell; there is no npm step and no Gradle.

```bash
ANDROID_BUILD_TOOLS=$ANDROID_HOME/build-tools/34.0.0 \
ANDROID_JAR=$ANDROID_HOME/platforms/android-34/android.jar \
KEYSTORE_PATH=/path/to/keystore.p12 KEYSTORE_PASSWORD=... KEY_PASSWORD=... \
bash native/build.sh
```

`native/build.sh` refuses to finish if the APK declares any permission, and prints the signer
certificate so a build can be checked against the published one. The GitHub workflow builds the same
APK on a tag.

## Layout

```
web/index.html   the probe page: the checks, the Arabic report, the copy button
native/          WebView shell, the native facts bridge, APK build script
docs/            the screenshot above
```

## Licence

MIT, see [LICENSE](LICENSE).
