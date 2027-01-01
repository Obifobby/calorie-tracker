# Calorie tracker

A daily calorie tracker you can install on your phone. Metric throughout.

- Search ~360 foods and ~145 recipes (many Bulgarian and European), log by the gram or quick-add a number of calories
- Daily limit with green / yellow / red colour coding
- History with averages, days logged and missed, 30-day chart
- Weight log with a 7-day trend line and a target-weight goal that sets the daily limit
- Works offline; all data stays on your device (backup and restore from a file)

**Install on Android:** open the site in Chrome → menu ⋮ → *Install app* (or *Add to Home screen*).

Nutrition values are typical averages per 100 g; check packaging for exact numbers.

About half of the recipes are adapted from [Public Domain Recipes](https://github.com/ronaldl29/public-domain-recipes) (Unlicense): converted to grams, shortened, and with some portions resized and seasonings left out of the count.

## Android app (APK)

`android/` wraps the same `index.html` in a small Android app (Android 8 or newer). The page is copied in at build time, so there is only one version to edit.

Build it with JDK 17+ and the Android SDK (platform 36), from the `android` folder:

    ./gradlew assembleRelease

The APK lands in `android/app/build/outputs/apk/release/`. Raise `versionCode` in `android/app/build.gradle` for every update.

Signing needs `android/keystore.properties` (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`) and the keystore it points to. Neither is committed. Keep both safe: Android only installs an update over the existing app if it is signed with the same key.

The APK keeps its own data, separate from the site. To move a log across, use *Save backup file* in one and *Restore from file* in the other.
