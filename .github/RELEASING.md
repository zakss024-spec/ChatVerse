# Releasing ChatVerse

A release builds a signed APK, publishes it on GitHub Releases, and updates `latest_version.json`
so installed apps show the in-app update prompt.

## One-time setup

1. Create a release keystore. Keep the file and passwords private and back them up: if the key is
   lost, installed apps cannot be updated and users must uninstall and reinstall.

   ```
   keytool -genkeypair -v -keystore chatverse-release.jks -alias chatverse \
     -keyalg RSA -keysize 2048 -validity 10000
   base64 -w0 chatverse-release.jks > keystore.b64   # on macOS: base64 -i chatverse-release.jks
   ```

2. In the GitHub repo open Settings, Secrets and variables, Actions, and add these repository secrets:

   | Secret | Value |
   |---|---|
   | `CHATVERSE_KEYSTORE_BASE64` | contents of `keystore.b64` |
   | `CHATVERSE_KEYSTORE_PASSWORD` | the keystore password |
   | `CHATVERSE_KEY_ALIAS` | `chatverse` (or the alias you chose) |
   | `CHATVERSE_KEY_PASSWORD` | the key password |

   Never commit the `.jks` file or these values.

## Publishing a version

```
git checkout main && git pull
git tag v0.2.0
git push origin v0.2.0
```

The workflow derives `versionCode` as `major*10000 + minor*100 + patch` (so `v0.2.0` is 200), so every
new tag must be higher than the last. When it finishes, apps on an older version see the update dialog.

## Notes

- The first signed build uses a different key than any earlier debug APK, so phones that have a debug
  build must uninstall it once before installing the signed one.
- Set `minimumSupportedVersionCode` in `latest_version.json` by hand to force an update on old versions.
