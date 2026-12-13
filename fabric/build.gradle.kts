/*
 * Copyright (C) 2026 Deagtom
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

plugins {
    kotlin("jvm")
    id("fabric-loom")
}

val common = project(":common").sourceSets.main.get()

dependencies {
    minecraft("com.mojang:minecraft:${property("minecraft_version")}")
    mappings(loom.officialMojangMappings())
    modImplementation("net.fabricmc:fabric-loader:${property("loader_version")}")
    modImplementation("net.fabricmc.fabric-api:fabric-api:${property("fabric_version")}")
    modImplementation("net.fabricmc:fabric-language-kotlin:${property("fabric_kotlin_version")}")
    modImplementation("com.cobblemon:fabric:${property("cobblemon_version")}") { isTransitive = false }

    // Loom strips nested jars. Cobblemon uses Graal for Showdown, including in singleplayer.
    runtimeOnly("org.graalvm.js:js:22.3.0")
    // Loom otherwise treats ICU as a client-only Minecraft library and hides it on dedicated servers.
    minecraftServerLibraries("com.ibm.icu:icu4j:71.1")
    implementation(common.output)
}

loom {
    mods {
        create("pokeshare") {
            sourceSet(sourceSets.main.get())
            sourceSet(common, project(":common"))
        }
    }
    runs {
        named("client") { runDir("run/client") }
        named("server") { runDir("run/server") }
        configureEach { ideConfigGenerated(true) }
    }
}

tasks.jar { from(common.output) }
