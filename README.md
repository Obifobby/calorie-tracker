# Calorie tracker

A daily calorie tracker you can install on your phone. Metric throughout.

- Search ~445 foods and ~300 recipes (many Bulgarian, Asian and European), log by the gram or quick-add a number of calories
- Daily limit with green / yellow / red colour coding
- History with averages, days logged and missed, 30-day chart
- Weight log with a 7-day trend line and a target-weight goal that sets the daily limit
- Works offline; all data stays on your device (backup and restore from a file)

**Install on Android:** open the site in Chrome → menu ⋮ → *Install app* (or *Add to Home screen*).

Nutrition values are typical averages per 100 g; check packaging for exact numbers.

**Recipe sources**

- About 85 recipes are adapted from [Public Domain Recipes](https://github.com/ronaldl29/public-domain-recipes) (Unlicense): converted to grams, shortened, some portions resized and most seasonings left out of the count.
- Ingredient amounts of 7 Bulgarian recipes, marked in the app, come from Kalorika, [Calories and macronutrients of 43 Ukrainian and Bulgarian home dishes](https://github.com/kalorika/ukrainian-bulgarian-dishes-nutrition), version 1.0, [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Methods, portions and nutrition values were added or changed here.
- 28 regional Bulgarian dishes were chosen from the Ministry of Tourism's [National Menu](https://www.tourism.government.bg/sites/tourism.government.bg/files/documents/2021-05/nacionalno_menyu_-_pdf.pdf), which names dishes without amounts. The amounts are typical home versions.
- The rest are standard home versions of common dishes.

## Android app (APK)

`android/` wraps the same `index.html` in a small Android app (Android 8 or newer). The page is copied in at build time, so there is only one version to edit.

Build it with JDK 17+ and the Android SDK (platform 36), from the `android` folder:

    ./gradlew assembleRelease

The APK lands in `android/app/build/outputs/apk/release/`. Raise `versionCode` in `android/app/build.gradle` for every update.

Signing needs `android/keystore.properties` (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`) and the keystore it points to. Neither is committed. Keep both safe: Android only installs an update over the existing app if it is signed with the same key.

The APK keeps its own data, separate from the site. To move a log across, use *Save backup file* in one and *Restore from file* in the other.
