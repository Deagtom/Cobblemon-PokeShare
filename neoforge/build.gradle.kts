plugins {
    kotlin("jvm")
    id("net.neoforged.moddev")
}

val common = project(":common").sourceSets.main.get()

repositories {
    maven("https://thedarkcolour.github.io/KotlinForForge/") {
        content { includeGroup("thedarkcolour") }
    }
}

neoForge {
    version = property("neoforge_version").toString()
    runs {
        create("client") { client() }
        create("server") {
            server()
            programArgument("--nogui")
        }
        configureEach { gameDirectory = layout.projectDirectory.dir("run/$name") }
    }
    mods {
        create("pokeshare") {
            sourceSet(sourceSets.main.get())
            sourceSet(common)
        }
    }
}

dependencies {
    implementation("com.cobblemon:neoforge:${property("cobblemon_version")}")
    implementation("thedarkcolour:kotlinforforge-neoforge:${property("kotlin_for_forge_version")}")
    implementation(common.output)
}

tasks.jar { from(common.output) }
