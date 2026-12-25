plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.nothingtube.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.nothingtube.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 141
        versionName = "2.4.0-beta11"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    val ksPath = System.getenv("NOTHINGTUBE_KEYSTORE_PATH")
    val ksFile = if (!ksPath.isNullOrBlank()) file(ksPath) else null
    if (ksFile != null && ksFile.exists()) {
        signingConfigs {
            create("release") {
                storeFile = ksFile
                storePassword = System.getenv("NOTHINGTUBE_STORE_PASSWORD") ?: ""
                keyAlias = System.getenv("NOTHINGTUBE_KEY_ALIAS") ?: ""
                keyPassword = System.getenv("NOTHINGTUBE_KEY_PASSWORD") ?: ""
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }

    sourceSets {
        getByName("main") {
            jniLibs.srcDir(layout.buildDirectory.dir("generated/byedpiJniLibs").get().asFile)
        }
    }

    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

val buildByeDpiNative by tasks.registering(Exec::class) {
    val outDir = layout.buildDirectory.dir("generated/byedpiJniLibs").get().asFile
    val scriptFile = rootProject.file("scripts/build_byedpi.sh")
    workingDir = rootProject.projectDir
    commandLine("bash", scriptFile.absolutePath, outDir.absolutePath)
    outputs.dir(outDir)
    onlyIf { scriptFile.exists() }
}

tasks.matching {
    it.name == "preBuild" || it.name.contains("JniLibFolders", ignoreCase = true)
}.configureEach {
    dependsOn(buildByeDpiNative)
}

dependencies {
    implementation(fileTree(mapOf("dir" to "libs", "include" to listOf("*.jar"))))

    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs_nio:2.1.5")

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.2")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    val composeBom = platform("androidx.compose:compose-bom:2024.06.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("io.coil-kt:coil-compose:2.6.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("androidx.webkit:webkit:1.11.0")
    implementation("com.github.teamnewpipe:NewPipeExtractor:v0.27.1")

    implementation("androidx.media3:media3-exoplayer:1.5.1")
    implementation("androidx.media3:media3-exoplayer-hls:1.5.1")
    implementation("androidx.media3:media3-datasource-okhttp:1.5.1")
    implementation("androidx.media3:media3-ui:1.5.1")
    implementation("androidx.media3:media3-effect:1.5.1")

    testImplementation("junit:junit:4.13.2")
}
