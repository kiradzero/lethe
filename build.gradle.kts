import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  id("net.fabricmc.fabric-loom")
  `maven-publish`
  id("org.jetbrains.kotlin.jvm") version "2.3.20"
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
}

tasks.processResources {
  inputs.property("version", version)

  filesMatching("fabric.mod.json") { expand("version" to version) }
}

tasks.withType<JavaCompile>().configureEach { options.release = 25 }

tasks.register("printClasspath") {
  doLast {
    val classpath = sourceSets.main.get().compileClasspath
    val paths = classpath.files.joinToString(separator = ":") { it.absolutePath }
    val outputFile = file("${rootProject.projectDir}/kotlinLspClasspath.sh")
    outputFile.writeText("#!/bin/bash\necho \"$paths\"")
    outputFile.setExecutable(true)
    println("Classpath written to: ${outputFile.absolutePath}")
  }
}

kotlin {
  compilerOptions {
    jvmTarget.set(JvmTarget.JVM_25)
    freeCompilerArgs.add("-Xskip-prerelease-check")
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

tasks.jar {
  inputs.property("projectName", project.name)

  from("LICENSE") { rename { "${it}_${project.name}" } }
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
