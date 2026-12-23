plugins {
    kotlin("jvm") version "2.5.0" apply false
    kotlin("plugin.serialization") version "2.5.0" apply false
    id("org.graalvm.buildtools.native") version "1.1.21" apply false
    id("com.vanniktech.maven.publish") version "0.37.0" apply false
}

group = "host.flux"
version = (project.properties["appVersion"] ?: "dev") as String

allprojects {
    repositories {
        google()
        mavenCentral()
    }
}

subprojects {
    apply(plugin = "kotlin")

    group = rootProject.group
    version = rootProject.version

    configure<org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension> {
        jvmToolchain(21)
    }

    tasks.withType<Test> {
        useJUnitPlatform()
    }

    tasks.named<Test>("test") {
        // Unit tests use the bundled pair and never consult a developer's package cache.
        systemProperty("fluxzero.templates.bundled", "true")
    }

    dependencies {
        "testImplementation"(kotlin("test"))
        "testImplementation"("io.mockk:mockk:1.14.13")
    }
}
