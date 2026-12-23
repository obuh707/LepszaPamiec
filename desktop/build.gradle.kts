import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import java.net.URI

// Wersja na Windows (Compose for Desktop). Korzysta z TYCH SAMYCH plików co aplikacja na Androida
// (app/src/main/java) – pomija tylko pliki typowo androidowe, które zastępuje src/main/kotlin.
plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
    sourceSets["main"].kotlin.srcDir("../app/src/main/java")
    sourceSets["main"].kotlin.exclude(
        "**/MainActivity.kt",
        "**/Delayed.kt",
        "**/SpeechInput.kt",
        "**/PlatformAndroid.kt",
        "**/TrenerProvider.kt",
    )
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation("org.jetbrains.compose.material:material-icons-core:1.7.3")
    implementation("org.json:json:20240303")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.9.0")
    implementation("com.alphacephei:vosk:0.3.45") // rozpoznawanie mowy offline
}

compose.desktop {
    application {
        mainClass = "pl.kognitest.DesktopMainKt"
        jvmArgs += listOf("-Dfile.encoding=UTF-8", "-Djna.encoding=UTF-8", "-Dsun.jnu.encoding=UTF-8")
        nativeDistributions {
            includeAllModules = true // dźwięk (javax.sound) i biblioteka natywna Vosk
            appResourcesRootDir.set(layout.buildDirectory.dir("appResources"))
            targetFormats(TargetFormat.Msi, TargetFormat.Exe)
            packageName = "KogniTest"
            packageVersion = "1.2.2"
            description = "KogniTest - trening pamieci"
            vendor = "KogniTest"
            windows {
                menu = true
                menuGroup = "KogniTest"
                shortcut = true
                dirChooser = true
                perUserInstall = true
                upgradeUuid = "5c3f2a1e-8d4b-4f6a-9e2c-7b1d0a9f3c41"
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Polski model Vosk (~50 MB) – pobierany raz i dołączany do aplikacji
// ---------------------------------------------------------------------------
val voskModelName = "vosk-model-small-pl-0.22"
val voskModelDir = layout.buildDirectory.dir("appResources/common/vosk-model-pl")
val voskZip = layout.buildDirectory.file("vosk/$voskModelName.zip")

val downloadVoskModel by tasks.registering {
    description = "Pobiera polski model rozpoznawania mowy Vosk"
    outputs.dir(voskModelDir)
    doLast {
        val target = voskModelDir.get().asFile
        if (File(target, "am").exists()) return@doLast
        val zip = voskZip.get().asFile
        zip.parentFile.mkdirs()
        if (!zip.exists() || zip.length() < 1_000_000) {
            logger.lifecycle("Pobieram model mowy $voskModelName...")
            URI("https://alphacephei.com/vosk/models/$voskModelName.zip").toURL().openStream().use { input ->
                zip.outputStream().use { input.copyTo(it) }
            }
        }
        project.copy {
            from(project.zipTree(zip))
            into(target)
            includeEmptyDirs = false
            eachFile { relativePath = RelativePath(true, *relativePath.segments.drop(1).toTypedArray()) }
        }
    }
}

tasks.matching { it.name == "prepareAppResources" || it.name == "run" }.configureEach { dependsOn(downloadVoskModel) }
