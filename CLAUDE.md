# Mealzy

Android calorie planner: Kotlin, XML layouts, Firebase Auth + Firestore, USDA FoodData Central search.

## Commands
- Build, test, lint: `./gradlew assembleDebug testDebugUnitTest lintDebug` (Gradle needs JDK 25)
- One test class: `./gradlew testDebugUnitTest --tests '*GoalSafetyTest'`
- Firestore rules: `cd firebase && npm ci && npm test` (starts the emulator)

## Setup
`local.properties` (never committed) may hold `USDA_API_KEY=...`; without it the app uses USDA's
rate-limited `DEMO_KEY`.

## Flow
`SplashActivity` → `Router` → login (`LoginActivity`), onboarding (`OnboardingActivity`) or Home (`HomeActivity`).
`PlannerActivity` plans meals; Home marks them consumed. Only consumed meals count toward the goal.

## Data
- `users/{uid}`: profile, `goalType`, `weeklySpeed`, `dailyCalorieGoal`, `profileCompleted`
- `users/{uid}/meals/{id}`: `date` (yyyy-MM-dd), `mealType`, `name`, `kcal`, `createdAt`, `status` (planned/consumed)
- Old documents may lack `status` (means consumed) or `goalType` (derive with `CalorieCalculator.resolveGoalType`).
- When a stored field changes, update `firebase/firestore.rules` and its tests too.

## Rules
- Firestore write tasks never complete offline. Report writes with `whenSaved`, not `addOnSuccessListener`.
- Weight-loss limits live in `GoalSafety` and must hold on every path that saves a goal.
- `minSdk` is 26; keep `lintDebug` free of errors.
- Conventional commits (`feat:`, `fix:`, `refactor:` ...), one change each, no AI co-author or attribution lines.
