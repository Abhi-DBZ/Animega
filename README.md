# Animega

Manga reader and anime player for Android 8.0 and newer.

Animega is an independent fork of [Animetail](https://github.com/Animetailapp/Animetail), which is based on
[Aniyomi](https://github.com/aniyomiorg/aniyomi) and [Mihon](https://github.com/mihonapp/mihon). Most of the work here is
theirs. Please report problems with Animega in this repository, not to them.

## Download

Get the APK from [Releases](https://github.com/Abhi-DBZ/Animega/releases). Most phones need the `arm64-v8a` file.

Animega installs next to Aniyomi and Animetail. To move your library, create a backup in the old app and restore it here.

## Release signing

Releases are made by GitHub Actions when `versionName` in `app/build.gradle.kts` is new and these repository secrets exist:

- `ANDROID_KEYSTORE_BASE64`: the PKCS12 keystore, base64 encoded
- `ANDROID_KEY_PROPERTIES`: lines with `storePassword=`, `keyAlias=` and `keyPassword=`

Without them the build is signed with a throwaway key and no release is made.

## Disclaimer

The developers of this app have no affiliation with the content providers. The app contains no content or extensions.

## License

[Apache License 2.0](LICENSE)
