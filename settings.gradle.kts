pluginManagement {
    repositories {
        maven {
            name = "GTNH Maven"
            url = uri("https://nexus.gtnewhorizons.com/repository/public/")
            content {
                includeGroup("com.gtnewhorizons")
                includeGroup("com.gtnewhorizons.retrofuturagradle")
            }
        }
        gradlePluginPortal()
        mavenCentral()
    }
}

// 不使用 foojay toolchain resolver：CI 里显式装 JDK 8 并通过
// -Porg.gradle.java.installations.paths 告知 Gradle。

rootProject.name = "RTGP-RoadWorks"
