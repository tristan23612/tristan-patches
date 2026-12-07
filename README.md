<p align="center">
  <img src="https://reseam.app/logo.svg" alt="Reseam logo" width="96">
</p>

<h1 align="center">Tristan Patches</h1>

<p align="center">A <a href="https://reseam.app">Reseam</a> patch made by Tristan</p>
<p align="center">
  <a href="https://reseam.app/add/?url=https%3A%2F%2Fgithub.com%2Ftristan23612%2Ftristan-patches"><img src="./.github/assets/add-to-reseam.svg" alt="Add to Reseam" height="48"></a>
</p>

## Patches

<!-- patches:start -->

### `com.dcinside.app.android` 5.3.34

| Patch | What it does |
|---|---|
| Ban List | Adds Reseam Settings to enable ban list |
| Disable post pum option | Adds Reseam Settings to disable post pum option |
| Gall Scope | Adds Reseam Settings to enable gall scope |
| Hide admin notice | Adds Reseam Settings to hide admin notice |
| Hide ads | Adds Reseam Settings to hide ads |
| Hide home elements | Adds Reseam Settings to hide home elements |
| Hide must read notice | Adds Reseam Settings to hide must read notice |
| Hide post bottom like view | Adds Reseam Settings to hide post bottom like view |
| Post long press | Adds Reseam Settings to enable post long press |
| Reseam settings entry |  |
| Show user id | Adds Reseam Settings to show user id |
| Spam test | Adds Reseam Settings to enable spam test |
| Spoof Signature |  |

### `com.xodo.pdf.reader`

| Patch | What it does |
|---|---|
| Enable Pro | Enables Pro features |
| Spoof Signature | Spoof the signature of the app so that it can bypass signature checks |

### Any app

| Patch | What it does |
|---|---|
| Change package name | Installs the app under another package name, so it runs next to the original. Some apps don't work this way. |
| Enable debugging | Marks the app debuggable, so adb can inspect it without root. |

<!-- patches:end -->

## Setup

- JDK 17.
- Android SDK, with `ANDROID_HOME` pointing at it.
- The `reseam` CLI, on `PATH` or at the path in `RESEAM_BIN`. Use the version that matches the plugin version in `settings.gradle.kts`. Releases ship Linux x64 and Windows x64 binaries; on other platforms [build it from source](https://reseam.app/docs/cli/install/).
- A signing key: `reseam bundle keygen --out ~/.reseam/bundle-signing.key`. It prints the public key users will trust. Keep the key file private and out of the repository.

## Build and test

```shell
./gradlew bundle
reseam bundle list build/reseam/tristan-patches.reseam
reseam patch app.apk \
  --bundle build/reseam/example-patches.reseam \
  --trust 7334652ea221f7eb75c811809bf61901a34100bd2405bf4436677dcf89dd183a \
  --enable "Enable debugging" \
  --output patched.apk
```

## Release

[Latest Release](https://github.com/tristan23612/reseam-patches/releases)

## License

AGPL-3.0-or-later.
