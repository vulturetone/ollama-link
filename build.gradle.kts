import org.jetbrains.intellij.platform.gradle.IntelliJPlatformType
import org.jetbrains.intellij.platform.gradle.tasks.VerifyPluginTask.FailureLevel
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm") version "2.4.21"
    id("org.jetbrains.intellij.platform")
}

group = "io.github.vulturetone"
version = providers.gradleProperty("pluginVersion").get()

// Compile against the CLion installed by Toolbox when it exists (override with -PplatformPath=<ide dir>);
// CI, and machines without it, download CLion platformVersion.
val localClion = File(System.getProperty("user.home"), ".local/share/JetBrains/Toolbox/apps/clion")
val localPlatform: String? = providers.gradleProperty("platformPath").orNull
    ?: localClion.absolutePath.takeIf { !providers.environmentVariable("CI").isPresent && File(localClion, "product-info.json").exists() }

dependencies {
    intellijPlatform {
        if (localPlatform != null) local(localPlatform) else clion(providers.gradleProperty("platformVersion"))
        pluginVerifier()
    }
    testImplementation("junit:junit:4.13.2")
}

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_21
    }
}

intellijPlatform {
    pluginVerification {
        // Kotlin generates an override of InlineCompletionProvider.isEditorTypeSupported (an @Internal default method
        // of a Kotlin interface) in every implementing class. The plugin does not use it, so internal API usage is
        // reported but does not fail the build.
        failureLevel = FailureLevel.entries.filterNot { it == FailureLevel.INTERNAL_API_USAGES || it.name == "NONE" }
        ides {
            if (localPlatform != null) local(localPlatform) else create(IntelliJPlatformType.CLion, providers.gradleProperty("platformVersion").get())
        }
    }
    buildSearchableOptions = false
    instrumentCode = false
    pluginConfiguration {
        ideaVersion {
            sinceBuild = "263.9005"
            untilBuild = "263.*"
        }
    }
}

// ./gradlew installPlugin -PpluginsDir=~/.local/share/JetBrains/CLion2026.3
tasks.register<Sync>("installPlugin") {
    val home = System.getProperty("user.home")
    from(zipTree(tasks.named<Zip>("buildPlugin").flatMap { it.archiveFile }))
    into(providers.gradleProperty("pluginsDir").map { File(it.replaceFirst(Regex("^~"), home)) })
    preserve {
        include("**")
        exclude("ollama-link/**")
    }
}
