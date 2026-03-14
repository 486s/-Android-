pluginManagement {
    repositories {
        // 阿里云公共镜像（优先）- 国内最快且无需认证
        maven("https://maven.aliyun.com/repository/public/")
        // 阿里云Google镜像（专门加速AndroidX/Google依赖）
        maven("https://maven.aliyun.com/repository/google/")
        // 阿里云Gradle插件镜像（加速Gradle插件下载）
        maven("https://maven.aliyun.com/repository/gradle-plugin/")
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        // 核心国内镜像（优先级从高到低）
        maven("https://maven.aliyun.com/repository/public/")      // 阿里云中央仓库
        maven("https://maven.aliyun.com/repository/google/")     // 阿里云Google仓库（适配AndroidX）
        // 移除：阿里云JitPack镜像（会401），改用官方JitPack
        maven("https://jitpack.io")                              // JitPack官方（国内可访问，无需认证）

        // 官方仓库（兜底，确保兼容性）
        google()
        mavenCentral()
        mavenLocal() // 本地仓库（如有本地依赖可保留）
    }
}


rootProject.name = "My Application"
include(":app")