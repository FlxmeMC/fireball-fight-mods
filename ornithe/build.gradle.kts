import org.gradle.api.tasks.compile.JavaCompile

plugins {
    id("java")
    id("fabric-loom") version "1.18-SNAPSHOT"
    id("ploceus") version "1.18-SNAPSHOT"
}

base {
    archivesName.set("${property("mod_id")}-ornithe")
}

version = "${property("mod_version")}+${property("minecraft_version")}"
group = "${property("maven_group")}"

repositories {
    mavenCentral()
    maven("https://repo.polyfrost.org/releases")
    maven("https://maven.ornithemc.net/releases")
    maven("https://maven.ornithemc.net/snapshots")
    maven("https://maven.fabricmc.net/")
    maven("https://libraries.minecraft.net/")
}

loom {
    clientOnlyMinecraftJar()
}

val oneconfigStubsSourceSet = sourceSets.create("oneconfigStubs") {
    java.srcDir("src/oneconfigStubs/java")
}

val oneconfigSourceSet = sourceSets.create("oneconfig") {
    java.srcDir("src/oneconfig/java")
    compileClasspath += sourceSets.main.get().output + sourceSets.main.get().compileClasspath + oneconfigStubsSourceSet.output
    runtimeClasspath += output + compileClasspath
}

dependencies {
    minecraft("com.mojang:minecraft:${property("minecraft_version")}")
    mappings(ploceus.featherMappings("${property("feather_build")}"))
    modImplementation("net.fabricmc:fabric-loader:${property("loader_version")}")

    ploceus.dependOsl("${property("osl_version")}", "client")

    add(oneconfigStubsSourceSet.compileOnlyConfigurationName, "org.polyfrost.oneconfig:config:1.8.0") {
        isTransitive = false
    }
    add(oneconfigStubsSourceSet.compileOnlyConfigurationName, "org.polyfrost.oneconfig:config-impl:1.8.0") {
        isTransitive = false
    }
    add(oneconfigSourceSet.compileOnlyConfigurationName, "org.polyfrost.oneconfig:config:1.8.0") {
        isTransitive = false
    }
    add(oneconfigSourceSet.compileOnlyConfigurationName, "org.polyfrost.oneconfig:config-impl:1.8.0") {
        isTransitive = false
    }

    testImplementation("junit:junit:4.13.2")
}

tasks.processResources {
    inputs.property("version", project.version)

    filesMatching("fabric.mod.json") {
        expand(mapOf("version" to project.version))
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    if (name == oneconfigSourceSet.compileJavaTaskName || name == oneconfigStubsSourceSet.compileJavaTaskName) {
        options.release.set(21)
    } else {
        options.release.set(8)
    }
}

java {
    withSourcesJar()
    sourceCompatibility = JavaVersion.VERSION_1_8
    targetCompatibility = JavaVersion.VERSION_1_8
}

tasks.jar {
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    from(oneconfigSourceSet.output)
}

tasks.named<Jar>("sourcesJar") {
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    from(oneconfigSourceSet.allSource)
}
