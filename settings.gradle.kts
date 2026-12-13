pluginManagement {
    repositories {
        maven("https://maven.fabricmc.net/") {
            content {
                includeGroup("fabric-loom")
                includeGroup("net.fabricmc")
            }
        }
        gradlePluginPortal()
        maven("https://maven.neoforged.net/releases")
        mavenCentral()
    }
}

rootProject.name = "Cobblemon-PokeShare"
include("common", "fabric", "neoforge")
