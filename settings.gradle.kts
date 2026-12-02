pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "Nooteen"
include(":app", ":core:domain", ":core:storage", ":design-system", ":protection-network", ":protection-visual", ":protection-audio", ":protection-response", ":commitment", ":accountability", ":recovery", ":guardian")
