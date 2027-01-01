plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ktlint)
}

// To add a language: one word here, then translate values/strings.xml into its folder
val languages = listOf("en", "iw")

android {
    namespace = "com.cleanfolder.app"
    compileSdk { version = release(37) { minorApiLevel = 2 } }

    defaultConfig {
        applicationId = "com.cleanfolder.app"
        minSdk = 26
        targetSdk = 37
        versionCode = 14
        versionName = "0.8.0"
        buildConfigField("String", "LANGUAGES", "\"${languages.joinToString(",")}\"")
    }
    androidResources {
        localeFilters += languages
        generateLocaleConfig = true
    }
    bundle { language { enableSplit = false } } // or Google Play leaves out the other languages
    dependenciesInfo {
        includeInApk = false // F-Droid does not accept Google's encrypted list
        includeInBundle = false
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    signingConfigs {
        // why: this key is worth nothing, it only lets test builds update each other
        create("preview") {
            storeFile = rootProject.file("test.p12")
            storePassword = "testtest"
            keyAlias = "test"
            keyPassword = "testtest"
        }
    }
    buildTypes {
        // unsigned: only the workflow signs it
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        create("preview") {
            initWith(getByName("release"))
            applicationIdSuffix = ".test"
            versionNameSuffix = "-test"
            signingConfig = signingConfigs.getByName("preview")
        }
    }
    flavorDimensions += "store"
    productFlavors {
        // looks for updates by itself
        create("github") {
            isDefault = true
            // Every phone has one of these two. Google Play gives each phone its own, so there all four can stay
            ndk.abiFilters += setOf("arm64-v8a", "armeabi-v7a")
        }
        create("play") // Google Play does that, so this one has no internet
    }
    lint {
        warningsAsErrors = true
        // why: a new version somewhere must not turn our checks red. Dependabot tells about it
        disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion", "OldTargetApi")
        // why: we never delete the cache of other apps to make room, so only the space that is really free counts
        disable += "UsableSpace"
        // why: computers with Android run the build for phones too, and this file has to stay small
        disable += "ChromeOsAbiSupport"
    }
    testOptions.unitTests {
        isIncludeAndroidResources = true
        all {
            it.environment("LC_ALL", "C.UTF-8") // or names in Hebrew cannot be written on some computers
            // The engine can be loaded only once, so Robolectric must not make a copy of it
            it.systemProperty("org.robolectric.packagesToNotAcquire", "net.sf.sevenzipjbinding")
            it.maxParallelForks = Runtime.getRuntime().availableProcessors().coerceAtMost(4)
            it.maxHeapSize = "2g"
            it.systemProperty("pictures", rootProject.file("build/pictures").path)
            it.systemProperty("looks", providers.gradleProperty("looks").getOrElse(""))
        }
    }
}

/** The news and the licenses, word for word as in the project, so that the app can show them. */
abstract class Texts : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val from: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val into: DirectoryProperty

    @get:Inject
    abstract val files: FileSystemOperations

    @TaskAction
    fun copy() {
        files.sync {
            from(this@Texts.from)
            into(this@Texts.into.dir("texts"))
        }
    }
}

val texts by tasks.registering(Texts::class) {
    from.from(rootProject.files("CHANGELOG.md", "LICENSE"), rootProject.fileTree("licenses"))
}

androidComponents {
    onVariants { it.sources.assets?.addGeneratedSourceDirectory(texts, Texts::into) }
    // why: the engine is most of the app. Packed, the download is less than half as big
    onVariants(selector().withFlavor("store" to "github")) { it.packaging.jniLibs.useLegacyPackaging = true }
}

kotlin {
    jvmToolchain(21)
    compilerOptions { allWarningsAsErrors = true }
}

// why: tests run on a computer, so they get the same engine for computers
configurations.matching { it.name.endsWith("UnitTestRuntimeClasspath") }.configureEach {
    exclude(group = "com.cleanzip.engine", module = "sevenzipjbinding-android")
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.biometric.compose)
    implementation(libs.activity.compose)
    implementation(libs.core.ktx)
    implementation(libs.coroutines)
    implementation(libs.engine)
    implementation(libs.lifecycle.compose)

    debugImplementation(libs.compose.test.manifest)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.test)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.engine.linux)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
}
