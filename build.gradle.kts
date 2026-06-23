import org.gradle.api.tasks.JavaExec
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  id("net.fabricmc.fabric-loom")
  `maven-publish`
  kotlin("jvm") version "2.4.0"
  kotlin("kapt") version "2.4.0"
  kotlin("plugin.serialization") version "2.4.0"
}

version = providers.gradleProperty("mod_version").get()

group = providers.gradleProperty("maven_group").get()

repositories {
  // Add repositories to retrieve artifacts from in here.
  // You should only use this when depending on other mods because
  // Loom adds the essential maven repositories to download Minecraft and libraries from
  // automatically.
  // See https://docs.gradle.org/current/userguide/declaring_repositories.html
  //
  // for more information about repositories.

  maven {
    name = "repo.pauli.fyiReleases"
    url = uri("https://repo.pauli.fyi/releases")
  }

  maven {
    name = "wispForestReleases"
    url = uri("https://maven.wispforest.io/releases")
  }

  maven {
    name = "JitPack"
    url = uri("https://jitpack.io")
  }

  maven {
    name = "MidnightDustReleases"
    url = uri("https://maven.midnightdust.eu/releases/")
  }
}

loom {
  splitEnvironmentSourceSets()

  mods {
    register("lethe") {
      sourceSet(sourceSets.main.get())
      sourceSet(sourceSets.getByName("client"))
    }
  }
}

fabricApi { configureDataGeneration { client = true } }

dependencies {
  // To change the versions see the gradle.properties file
  minecraft("com.mojang:minecraft:${providers.gradleProperty("minecraft_version").get()}")

  implementation("net.fabricmc:fabric-loader:${providers.gradleProperty("loader_version").get()}")

  // Fabric API. This is technically optional, but you probably want it anyway.
  implementation(
      "net.fabricmc.fabric-api:fabric-api:${providers.gradleProperty("fabric_api_version").get()}"
  )
  implementation(
      "net.fabricmc:fabric-language-kotlin:${providers.gradleProperty("fabric_kotlin_version").get()}"
  )
  implementation("net.silkmc:silk-core:${providers.gradleProperty("silk_version").get()}")
  implementation("net.silkmc:silk-commands:${providers.gradleProperty("silk_version").get()}")
  implementation("net.silkmc:silk-game:${providers.gradleProperty("silk_version").get()}")
  implementation("net.silkmc:silk-igui:${providers.gradleProperty("silk_version").get()}")
  implementation("net.silkmc:silk-network:${providers.gradleProperty("silk_version").get()}")
  implementation("net.silkmc:silk-persistence:${providers.gradleProperty("silk_version").get()}")

  // MidnightLib — config library (server/client tweakables + ModMenu-provided screen + /config).
  // Coordinate is `<lib>+<mc-minor>-fabric`; MidnightLib publishes per MC minor (26.1), not patch.
  val midnightlibVersion = providers.gradleProperty("midnightlib_version").get()
  val mcMinor =
      providers.gradleProperty("minecraft_version").get().split(".").take(2).joinToString(".")
  val midnightlib =
      if (midnightlibVersion.contains("+")) "eu.midnightdust:midnightlib:$midnightlibVersion"
      else "eu.midnightdust:midnightlib:$midnightlibVersion+$mcMinor-fabric"
  implementation(midnightlib) {
    exclude(group = "net.fabricmc.fabric-api")
    exclude(group = "com.terraformersmc") // ModMenu is optional; picked up at runtime if present.
  }

  testImplementation("org.junit.jupiter:junit-jupiter-api:5.11.4")
  testRuntimeOnly("org.junit.jupiter:junit-jupiter-engine:5.11.4")
  testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test { useJUnitPlatform() }

tasks.processResources {
  inputs.property("version", version)

  filesMatching("fabric.mod.json") { expand("version" to version) }
}

tasks.withType<JavaCompile>().configureEach {
  options.release = 25
  options.compilerArgs.add("-Xlint:-options")
}

tasks.register("printClasspath") {
  doLast {
    val baseClasspath = sourceSets.main.get().compileClasspath.files

    val loomConfigs =
        listOf(
            "minecraftCommonNamedCompile",
            "minecraftClientOnlyNamedCompile",
        )
    val loomClasspath =
        loomConfigs.mapNotNull { configurations.findByName(it) }.flatMap { it.files }

    val classpath =
        (baseClasspath + loomClasspath)
            .distinctBy { it.absolutePath }
            .filter { it.exists() }
            .joinToString(":") { it.absolutePath }

    val outputFile = file("${rootProject.projectDir}/kotlinLspClasspath.sh")
    outputFile.writeText("#!/bin/bash\necho '$classpath'")
    outputFile.setExecutable(true)
    println("Classpath written to: ${outputFile.absolutePath}")
  }
}

kotlin {
  compilerOptions {
    jvmTarget.set(JvmTarget.JVM_25)
    freeCompilerArgs.add("-Xskip-prerelease-check")
    freeCompilerArgs.add("-Xsuppress-version-warnings")
  }
}

java {
  // Loom will automatically attach sourcesJar to a RemapSourcesJar task and to the "build" task
  // if it is present.
  // If you remove this line, sources will not be generated.
  withSourcesJar()

  sourceCompatibility = JavaVersion.VERSION_25
  targetCompatibility = JavaVersion.VERSION_25
}

kapt {
  javacOptions {
    option("-nowarn", "") // Suppress source java version warning
  }
}

val projectName = project.name

tasks.jar {
  inputs.property("projectName", projectName)

  from("LICENSE") { rename { "${it}_$projectName" } }
}

// configure the maven publication
publishing {
  publications { register<MavenPublication>("mavenJava") { from(components["java"]) } }

  // See https://docs.gradle.org/current/userguide/publishing_maven.html for information on how to
  // set up publishing.
  repositories {
    // Add repositories to publish to here.
    // Notice: This block does NOT have the same function as the block in the top level.
    // The repositories here will be used for publishing your artifact, not for
    // retrieving dependencies.
  }
}

val devUsername = providers.gradleProperty("dev_username").orElse("Kirachan")

tasks.named<JavaExec>("runClient") { args("--username", devUsername.get()) }
