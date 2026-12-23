import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar
import org.ajoberstar.grgit.Grgit
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

plugins {
    id("java")
    id("com.gradleup.shadow") version "9.6.1"
    id("io.freefair.lombok") version "9.8.3"
    id("org.ajoberstar.grgit") version "5.3.3"
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

lombok {
    version = "1.18.48"
}

val git = runCatching {
    Grgit.open(mapOf("currentDir" to rootDir))
}.getOrNull()

val gitHash = git?.head()?.abbreviatedId ?: "nogit"
val gitBranch = git?.branch?.current()?.name ?: "detached"
val buildDate = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))
val dirtySuffix = if (git?.status()?.isClean == false) "-dev" else ""

val MAINTAINERS = listOf("Jazzkuh")
val BUILD_NUMBER = "$buildDate+$gitBranch-$gitHash$dirtySuffix"

group = "com.jazzkuh.m0nitor"
version = "$gitHash$dirtySuffix"

repositories {
    mavenLocal()
    mavenCentral()
    maven("https://jitpack.io")
}

dependencies {
    implementation("com.github.Jazzkuh.ModuleManager:generic:b1c2b8d9ca")

    implementation("org.spongepowered:configurate-yaml:4.2.0")
    implementation("org.spongepowered:configurate-core:4.2.0")

    implementation("ch.qos.logback:logback-classic:1.6.8")
    implementation("org.jetbrains:annotations:26.0.2")
    implementation("com.google.code.gson:gson:2.11.0")

    implementation("io.github.sparkjavateam:spark-core:2.9.4")
    implementation("org.java-websocket:Java-WebSocket:1.5.4")

    implementation("com.github.LabyStudio:java-spotify-api:1.5.1")
    implementation("io.github.zeroone3010:yetanotherhueapi:3.0.0-beta-2")
    implementation("org.bouncycastle:bctls-jdk18on:1.85")
}

tasks.jar {
    enabled = false
}

tasks.withType<ShadowJar> {
    archiveFileName.set("deamon.jar")
    mergeServiceFiles()

    manifest {
        attributes["Main-Class"] = "com.jazzkuh.m0nitor.DeamonBootstrap"
        attributes["Built-By"] = System.getProperty("user.name")
        attributes["Built-JDK"] = System.getProperty("java.version")
        attributes["Build-Time"] = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))
        attributes["Build-Number"] = BUILD_NUMBER
        attributes["Implementation-Version"] = version
        attributes["Maintainers"] = MAINTAINERS.joinToString(", ")
    }
}

tasks.register<Exec>("macApp") {
    group = "distribution"
    dependsOn(tasks.shadowJar)

    val jpackage = javaToolchains.launcherFor { languageVersion = JavaLanguageVersion.of(25) }
    val outputDirectory = layout.buildDirectory.dir("app").get().asFile

    doFirst {
        outputDirectory.deleteRecursively()
    }

    executable(jpackage.get().metadata.installationPath.file("bin/jpackage").asFile.absolutePath)
    args(
        "--type", "app-image",
        "--name", "M0NITOR Deamon",
        "--input", layout.buildDirectory.dir("libs").get().asFile.absolutePath,
        "--main-jar", "deamon.jar",
        "--icon", file("src/main/resources/app.icns").absolutePath,
        "--mac-package-identifier", "com.jazzkuh.m0nitor",
        "--dest", outputDirectory.absolutePath
    )
}

tasks.withType<JavaCompile> {
    options.compilerArgs.add("-parameters")
}
