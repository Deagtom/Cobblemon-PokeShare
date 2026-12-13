/*
 * Copyright (C) 2026 Deagtom
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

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

val modMetadata = listOf(
    "mod_id", "mod_name", "mod_author", "mod_license", "mod_description",
    "mod_homepage", "mod_sources", "mod_issues", "minecraft_version", "cobblemon_version",
    "loader_version", "fabric_version", "fabric_kotlin_version", "kotlin_for_forge_version"
).associateWith { providers.gradleProperty(it).get() } + ("version" to version.toString())

subprojects {
    apply(plugin = "org.jetbrains.kotlin.jvm")
    extensions.configure<org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension> {
        jvmToolchain(21)
    }
    extensions.configure<BasePluginExtension> {
        archivesName.set("${modMetadata.getValue("mod_id")}-${project.name}")
    }
    repositories {
        exclusiveContent {
            forRepository { maven("https://maven.impactdev.net/repository/development/") }
            filter { includeGroup("com.cobblemon") }
        }
        mavenCentral()
    }

    tasks.withType<JavaExec>().matching { it.name == "runServer" }.configureEach {
        standardInput = System.`in`
    }

    tasks.withType<ProcessResources>().configureEach {
        inputs.properties(modMetadata)
        filteringCharset = "UTF-8"
        filesMatching(listOf("fabric.mod.json", "META-INF/neoforge.mods.toml")) {
            expand(modMetadata)
        }
    }

    tasks.named<Jar>("jar") {
        inputs.properties(modMetadata)
        from(rootProject.file("LICENSE"))
        from(rootProject.file("gradle/NOTICE.txt.in")) {
            rename { "NOTICE.txt" }
            filteringCharset = "UTF-8"
            expand(modMetadata)
        }
    }
}

tasks.assemble { dependsOn(":fabric:assemble", ":neoforge:assemble") }
tasks.check { dependsOn(":common:check", ":fabric:check", ":neoforge:check") }
