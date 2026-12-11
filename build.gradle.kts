plugins {
    java
}

// Adjust `paperApiVersion` to the exact published Paper API build for your server.
val paperApiVersion = "26.4.build.61-alpha"
val javaVersion = 25

group = "com.ucucraft"
version = "0.5.0"

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:$paperApiVersion")
    // Optional at runtime. Items supplies the hammer access contract, Countries supplies claims.
    compileOnly("net.ucucraft:UcucraftItems:1.3.0")
    if (file("../ucucraft-countries").isDirectory) {
        compileOnly("com.ucucraft:countries:1.3.0")
    } else {
        compileOnly(files("libs/countries-1.3.0.jar"))
    }
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(javaVersion))
    }
}

tasks.processResources {
    filteringCharset = "UTF-8"
    val props = mapOf("version" to version)
    inputs.properties(props)
    filesMatching("plugin.yml") {
        expand(props)
    }
}

tasks.compileJava {
    options.encoding = "UTF-8"
}
