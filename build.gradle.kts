plugins {
    id("com.gtnewhorizons.retrofuturagradle") version "2.0.6"
}

group = "org.rtgproads"
version = "0.1.0"

base {
    archivesName.set("RTGP-RoadWorks-1.12.2")
}

minecraft {
    mcVersion = "1.12.2"
    username = "Developer"
}

repositories {
    mavenCentral()
}

dependencies {
    // 编译期依赖，CI 下到 libs/（见 .github/workflows/build.yml）
    compileOnly(files("libs/cavebiomesapi-1.1.6.jar"))
    compileOnly(rfg.deobf(files("libs/RTGP-SkyRailway-1.12.2-9.1.0-0.5.7.jar")))
}

java {
    // 产物必须是 Java 8 字节码。
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(8))
    }
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.isFork = true
    options.forkOptions.jvmArgs = listOf("-Xmx4G")
}

tasks.withType<Jar> {
    manifest {
        attributes(
            "Implementation-Vendor" to "bugedeyanzi",
            "Implementation-Title" to "RTGP-RoadWorks",
            "Implementation-Version" to project.version
        )
    }
}
