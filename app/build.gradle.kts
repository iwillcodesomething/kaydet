import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// İmza bilgileri repoda tutulmaz. signing.properties varsa release APK onunla imzalanır,
// yoksa debug anahtarıyla imzalanır (yalnızca deneme için).
val signingProps = Properties().apply {
    val f = rootProject.file("signing.properties")
    if (f.exists()) f.inputStream().use { load(it) }
    // CI: imza bilgileri ortam değişkenlerinden (GitHub secret'ları) gelir.
    System.getenv("KAYDET_STORE_FILE")?.takeIf { it.isNotBlank() }?.let {
        setProperty("storeFile", it)
        setProperty("storePassword", System.getenv("KAYDET_STORE_PASSWORD"))
        setProperty("keyAlias", System.getenv("KAYDET_KEY_ALIAS"))
        setProperty("keyPassword", System.getenv("KAYDET_KEY_PASSWORD"))
    }
}

android {
    namespace = "io.github.iwillcodesomething.kaydet"
    compileSdk = 35

    defaultConfig {
        applicationId = "io.github.iwillcodesomething.kaydet"
        minSdk = 29
        targetSdk = 35
        versionCode = 10
        versionName = "0.10.0"
    }

    signingConfigs {
        if (signingProps.getProperty("storeFile") != null) {
            create("release") {
                storeFile = file(signingProps.getProperty("storeFile"))
                storePassword = signingProps.getProperty("storePassword")
                keyAlias = signingProps.getProperty("keyAlias")
                keyPassword = signingProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            isReturnDefaultValues = false
            all { test ->
                // Robolectric Android jar'ını Maven Central yerine başka bir yansıdan almak için (isteğe bağlı).
                System.getenv("ROBOLECTRIC_REPO_URL")?.let { test.systemProperty("robolectric.dependency.repo.url", it) }
                // Ölçüm testleri yalnızca istenince çalışır: KAYDET_BENCH=1 ./gradlew testDebugUnitTest
                System.getenv("KAYDET_BENCH")?.let { test.systemProperty("kaydet.bench", it) }
            }
        }
    }
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }
}

dependencies {
    // Yalnızca testlerde kullanılır; APK'ye girmez.
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
}
