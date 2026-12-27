# Mealzy

An Android app that works out your daily calorie goal, helps you plan meals around it, and shows how you are doing. It knows common Filipino dishes offline and finds everything else in the USDA food database.

<p>
  <img src="docs/images/home.webp" width="190" alt="Home: calories eaten and left today, with protein, carbs and fat">
  <img src="docs/images/planner.webp" width="190" alt="Planner: choose a meal type, search for food and plan it">
  <img src="docs/images/history.webp" width="190" alt="History: calories per day against the goal, and the weight trend">
  <img src="docs/images/dark_history.webp" width="190" alt="History in dark mode">
</p>

The pictures come from the app's own screen tests and show sample data. [See a short tour](docs/images/tour.gif).

## What it does

- **Calorie goal** from your age, height, weight, activity and pace (Mifflin-St Jeor)
- **Meal planning** by day, with offline foods, USDA search and your own custom meals
- **Protein, carbs and fat**, added up for the day; foods without data show "—", never a made-up 0
- **Weight log** with a trend, and an offer to update the goal when your weight changes
- **Weekly charts** of calories against your goal
- **Works offline**: changes are saved on the phone and sent later
- **Light and dark mode**, password reset, and deleting your account with all its data

Weight-loss goals are limited to adults and to at least 800 kcal a day. Goals under the recommended minimum (1,200 or 1,500 kcal) need an extra confirmation. Mealzy gives estimates, not medical advice.

## Install

Download the APK from the [latest release](../../releases/latest) on a phone with Android 8.0 or newer and open it. Android asks you to allow installs from your browser, because the app isn't on Google Play.

## How it is built

Kotlin, XML layouts, coroutines and `StateFlow`, Firebase Authentication, Cloud Firestore.

```mermaid
flowchart LR
    A[Activity<br>draws the state] -->|user actions| V[ViewModel<br>StateFlow]
    V --> A
    V --> D[domain<br>calorie and safety rules]
    V --> R[Repositories<br>interfaces]
    R --> F[(Firebase Auth<br>and Firestore)]
    R --> U[USDA<br>FoodData Central]
```

- `domain/` is plain Kotlin: calorie math, portions, safety limits.
- `data/` hides Firebase and USDA behind interfaces, so the tests run on in-memory fakes.
- `ui/` has one package per screen. The charts are a small custom view, without a chart library.
- `AppContainer` connects everything by hand; there is no dependency injection framework.
- `firebase/firestore.rules` lets people reach only their own data and checks every value, including the weight-loss limits.

Unit tests, screen tests (Robolectric), lint and the Firestore rules tests run on every push.

## Build it yourself

You need **JDK 25** and the **Android SDK**; Android Studio brings the SDK.

1. Clone the repository and open it in Android Studio, or create `local.properties` with `sdk.dir=/path/to/Android/sdk`.
2. Build and test:

   ```bash
   ./gradlew assembleDebug testDebugUnitTest lintDebug
   ```

   The APK is in `app/build/outputs/apk/debug/`.
3. Optional: add `USDA_API_KEY=...` to `local.properties` ([free key](https://fdc.nal.usda.gov/api-key-signup.html)). Without it, food search uses a shared demo key that stops working for a while when its limit is reached.

**Use your own Firebase project** for anything beyond a look around. Create one with an Android app named `com.mealzy.app`, turn on Email/Password sign-in and Firestore, replace `app/google-services.json`, and publish `firebase/firestore.rules` in the console.

To test the rules (Node.js 22 and Java 21 or newer):

```bash
cd firebase && npm ci && npm test
```

[How releases are made](docs/RELEASING.md)

## Who made it

Mealzy began as a finals project by four students. That original is kept unchanged as [v1.0.0](../../releases/tag/v1.0.0).

| Version | People |
|---|---|
| **v1: the original app** | [Johann Ballesteros](https://github.com/johann-ballesteros), [Enzo Carnate](https://github.com/enzocrnt), [Eyric Bandong](https://github.com/cirye-TB), [Matthew Velasco](https://github.com/machuu-commits) |
| **v2: this version** | [Enzo Carnate](https://github.com/enzocrnt), building on the team's work |

New in v2: the architecture, tests and CI, Firestore rules, macros, weight log, charts, dark mode, account deletion, support for Android 8 to 15 (v1 needed Android 16), and fixes such as saving while offline.

There is no license yet, so please ask before reusing the code.
