# EOCAlert for Android

A thin Android app for [EOCAlert](https://github.com/EOCAlert/eocalert). It shows the municipality's
own EOCAlert site full screen, so new features arrive with the site, without an app update.

It runs on phones and tablets with Android 10 or later. The app is optional: EOCAlert also works in
any browser.

## Try it in the emulator

You need a recent [Android Studio](https://developer.android.com/studio).

1. In the `eocalert` repository, add `10.0.2.2` to `ALLOWED_HOSTS` in `.env`, then start EOCAlert
   (`scripts/run.sh`). That address is how the emulator sees your computer.
2. Open this folder in Android Studio, choose an emulator, and press **Run**.

In the emulator, the app opens the site running on your computer, at port 8000. If it isn't running,
the app tries the site in its settings instead. If it can't reach that one either, it opens yours as
soon as you start it.

## Settings for your municipality

[`config/defaults.properties`](config/defaults.properties) holds the site's address, the app's name,
and its application ID. To use your own:

1. Copy the `local-android.example` folder and name the copy `local-android`.
2. Put your values in `local-android/settings.properties`. Any line you leave out keeps its default.
3. Build the app again.

Everything in `local-android` is yours. Git ignores that folder, so pulling a new version of this
project never changes it. Keep a backup: every update of your app needs the same application ID.

## Check your changes

```bash
scripts/shared/check.sh
```

It checks the formatting and the code, runs the tests, and builds the app. GitHub runs the same
script on every pull request.

## Maintainer

EOCAlert is maintained by John Borchert (john@johnborchert.com). Issues are welcome; see
[CONTRIBUTING](CONTRIBUTING.md).

To report a security problem, use **Report a vulnerability** in this repository's Security tab, not
email or a public issue.

## License

[Apache 2.0](LICENSE). Copies keep the [NOTICE](NOTICE) file.
