pluginManagement {
    repositories {
        mavenLocal {
            content {
                includeGroup("dev.galacticraft")
                includeGroup("dev.galacticraft.mojarn")
            }
        }
        maven("https://maven.fabricmc.net/") {
            name = "Fabric"
            content {
                includeGroup("net.fabricmc")
                includeGroup("net.fabricmc.fabric-api")
                includeGroup("net.fabricmc.unpick")
                includeGroup("fabric-loom")
            }
        }
        maven("https://maven.pkg.github.com/teamgalacticraft/mojarn") {
            content {
                includeGroup("dev.galacticraft")
                includeGroup("dev.galacticraft.mojarn")
            }
            credentials {
                username = providers.gradleProperty("gpr.user").getOrNull() ?: System.getenv("GITHUB_ACTOR")
                password = providers.gradleProperty("gpr.key").getOrNull() ?: System.getenv("GITHUB_TOKEN")
            }
        }
        gradlePluginPortal()
        mavenCentral()
    }
}

rootProject.name = "Galacticraft"