import java.io.StringReader
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.google.gms.google.services)
}

// Read local.properties through Gradle's providers so the configuration cache
// notices when the file changes.
val localProps = Properties().apply {
    val text = providers.fileContents(
        rootProject.layout.projectDirectory.file("local.properties")
    ).asText
    if (text.isPresent) load(StringReader(text.get()))
}

android {
    namespace = "com.mealzy.app"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.mealzy.app"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        buildConfigField(
            "String",
            "USDA_API_KEY",
            "\"${localProps.getProperty("USDA_API_KEY", "DEMO_KEY").trim()}\""
        )
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.material)
    testImplementation(libs.json) // the Android stubs of org.json throw in unit tests
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
}

// FirestoreRulesLimitsTest reads the rules, so changing them must rerun the unit tests.
tasks.withType<Test>().configureEach {
    inputs.file(rootProject.file("firebase/firestore.rules"))
}
