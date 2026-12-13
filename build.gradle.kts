plugins {
    base
    kotlin("jvm") version "2.2.20" apply false
    id("fabric-loom") version "1.10.5" apply false
    id("net.neoforged.moddev") version "2.0.143" apply false
}

allprojects {
    group = "dev.pokeshare"
    version = providers.gradleProperty("mod_version").get()
}

subprojects {
    apply(plugin = "org.jetbrains.kotlin.jvm")
    extensions.configure<org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension> {
        jvmToolchain(21)
    }
    extensions.configure<BasePluginExtension> {
        archivesName.set("pokeshare-${project.name}")
    }
    repositories {
        exclusiveContent {
            forRepository { maven("https://maven.impactdev.net/repository/development/") }
            filter { includeGroup("com.cobblemon") }
        }
        mavenCentral()
    }

    val modVersion = version.toString()
    tasks.withType<JavaExec>().matching { it.name == "runServer" }.configureEach {
        standardInput = System.`in`
    }

    tasks.withType<ProcessResources>().configureEach {
        inputs.property("version", modVersion)
        filesMatching(listOf("fabric.mod.json", "META-INF/neoforge.mods.toml")) {
            expand("version" to modVersion)
        }
    }
}

tasks.assemble { dependsOn(":fabric:assemble", ":neoforge:assemble") }
tasks.check { dependsOn(":common:check", ":fabric:check", ":neoforge:check") }
