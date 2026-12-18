plugins {
    java
}

// Adjust `paperApiVersion` to the exact published Paper API build for your server.
val paperApiVersion = "26.4.build.61-alpha"
val javaVersion = 25

group = "com.ucucraft"
version = "0.10.0"

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:$paperApiVersion")
    // Optional at runtime. Items supplies the hammer access contract, Countries supplies claims.
    compileOnly("net.ucucraft:ucucraft-items:0.9.0")
    if (file("../ucucraft-countries").isDirectory) {
        compileOnly("com.ucucraft:ucucraft-countries:0.9.0")
    } else {
        compileOnly(files("libs/ucucraft-countries-0.9.0.jar"))
    }
    testImplementation("io.papermc.paper:paper-api:$paperApiVersion")
    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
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
