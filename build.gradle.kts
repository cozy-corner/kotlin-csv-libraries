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

tasks.register("dependencySizes") {
    description = "Prints the transitive runtime dependencies of each CSV library, resolved in isolation."
    val libraries = mapOf(
        "kotlin-csv 2.x" to listOf("com.jsoizo:kotlin-csv-jvm:2.1.0"),
        "kotlin-csv 1.x" to listOf("com.github.doyaaaaaken:kotlin-csv-jvm:1.10.0"),
        "Commons CSV" to listOf("org.apache.commons:commons-csv:1.14.1"),
        "FastCSV" to listOf("de.siegmar:fastcsv:4.4.1"),
        "univocity" to listOf("com.univocity:univocity-parsers:2.9.1"),
        "Jackson CSV" to listOf(
            "com.fasterxml.jackson.dataformat:jackson-dataformat-csv:2.23.0",
            "com.fasterxml.jackson.module:jackson-module-kotlin:2.23.0",
        ),
        "OpenCSV" to listOf("com.opencsv:opencsv:5.12.0"),
    )
    doLast {
        for ((name, coordinates) in libraries) {
            val configuration = project.configurations.detachedConfiguration(
                *coordinates.map { project.dependencies.create(it) }.toTypedArray(),
            )
            val artifacts = configuration.resolvedConfiguration.resolvedArtifacts
                .filterNot { it.moduleVersion.id.group == "org.jetbrains.kotlin" && it.name.startsWith("kotlin-stdlib") }
                .filterNot { it.moduleVersion.id.group == "org.jetbrains" && it.name == "annotations" }
                .sortedBy { it.name }
            val totalKb = artifacts.sumOf { it.file.length() } / 1024
            println("## $name: ${artifacts.size} jars, $totalKb KB")
            artifacts.forEach { println("  ${it.moduleVersion.id} ${it.file.length() / 1024} KB") }
        }
    }
}
