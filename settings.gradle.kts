pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "SiagaSatwa"

include(":app")
include(":core:model")
include(":core:ui")
include(":core:sensor")
include(":core:location")
include(":core:network")
include(":core:ai")
include(":core:data")
include(":feature:report")
include(":feature:map")
include(":feature:safety")
include(":feature:responder")
include(":feature:account")
