plugins {
    id("net.fabricmc.fabric-loom") version "1.19.7"
    java
}

val modVersion = project.property("mod_version").toString()
val mavenGroup = project.property("maven_group").toString()
val archivesBaseName = project.property("archives_base_name").toString()
val minecraftVersion = project.property("minecraft_version").toString()
val loaderVersion = project.property("loader_version").toString()
val fabricApiVersion = project.property("fabric_api_version").toString()

version = "$modVersion-mc$minecraftVersion-fabric"
group = mavenGroup

base {
    archivesName.set(archivesBaseName)
}

loom {
    splitEnvironmentSourceSets()

    mods {
        create("finlandia") {
            sourceSet(sourceSets["main"])
            sourceSet(sourceSets["client"])
        }
    }
}

repositories {
    mavenCentral()
}

dependencies {
    minecraft("com.mojang:minecraft:$minecraftVersion")
    implementation("net.fabricmc:fabric-loader:$loaderVersion")
    implementation("net.fabricmc.fabric-api:fabric-api:$fabricApiVersion")

    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
    withSourcesJar()
}

tasks {
    processResources {
        val props = mapOf(
            "version" to modVersion,
            "minecraft_version" to minecraftVersion,
            "loader_version" to loaderVersion
        )
        inputs.properties(props)
        filteringCharset = "UTF-8"
        filesMatching("fabric.mod.json") {
            expand(props)
        }
    }

    withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.release.set(25)
    }

    jar {
        from("LICENSE") {
            rename { "${it}_$archivesBaseName" }
        }
    }

    named<Jar>("sourcesJar") {
        exclude("finlandia-maps/**")
    }

    test {
        useJUnitPlatform()
    }
}
