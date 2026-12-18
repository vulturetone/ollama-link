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
val platformPath: String? = providers.gradleProperty("platformPath").orNull
    ?: localClion.absolutePath.takeIf { !providers.environmentVariable("CI").isPresent && File(localClion, "product-info.json").exists() }

dependencies {
    intellijPlatform {
        if (platformPath != null) local(platformPath) else clion(providers.gradleProperty("platformVersion"))
    }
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
