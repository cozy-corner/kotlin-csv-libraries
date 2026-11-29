plugins {
    kotlin("jvm") version "2.4.21"
    kotlin("plugin.allopen") version "2.4.21"
    id("me.champeau.jmh") version "0.7.4"
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("com.jsoizo:kotlin-csv-jvm:2.1.0")
    implementation("com.github.doyaaaaaken:kotlin-csv-jvm:1.10.0")
    implementation("org.apache.commons:commons-csv:1.14.1")
    implementation("de.siegmar:fastcsv:4.4.1")
    implementation("com.univocity:univocity-parsers:2.9.1")
    implementation("com.fasterxml.jackson.dataformat:jackson-dataformat-csv:2.23.0")
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin:2.23.0")
    implementation("com.opencsv:opencsv:5.12.0")

    testImplementation(kotlin("test"))
    testImplementation("org.junit.jupiter:junit-jupiter-params:5.10.1")
}

allOpen {
    annotation("org.openjdk.jmh.annotations.State")
}

tasks.test {
    useJUnitPlatform()
}

jmh {
    warmupIterations.set(3)
    iterations.set(5)
    fork.set(1)
    jvmArgs.set(listOf("-Xmx2g"))
    profilers.set(listOf("gc"))
    resultFormat.set("JSON")
}
