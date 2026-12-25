pluginManagement {
    val useCnMirror = providers.gradleProperty("useCnMirror").orNull?.toBooleanStrictOrNull() == true ||
        providers.environmentVariable("USE_CN_MIRROR").orNull?.toBooleanStrictOrNull() == true
    repositories {
        if (useCnMirror) {
            maven { url = uri("https://maven.aliyun.com/repository/gradle-plugin") }
            maven { url = uri("https://maven.aliyun.com/repository/google") }
            maven { url = uri("https://maven.aliyun.com/repository/public") }
        }
        google {
            content {
                includeGroupByRegex("androidx.*")
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    val useCnMirror = providers.gradleProperty("useCnMirror").orNull?.toBooleanStrictOrNull() == true ||
        providers.environmentVariable("USE_CN_MIRROR").orNull?.toBooleanStrictOrNull() == true
    repositories {
        if (useCnMirror) {
            maven { url = uri("https://maven.aliyun.com/repository/google") }
            maven { url = uri("https://maven.aliyun.com/repository/public") }
        }
        google()
        mavenCentral()
    }
}

rootProject.name = "TwinBridge Android"
include(":app")
