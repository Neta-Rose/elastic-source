import org.gradle.api.tasks.bundling.Zip
import java.util.Properties

plugins {
    base
    wrapper
}

val esVersion = providers.gradleProperty("esVersion").get()
val bundleName = providers.gradleProperty("bundleName").get()
val javaToolchain = providers.gradleProperty("javaToolchain").get().toInt()

allprojects {
    group = providers.gradleProperty("group").get()
    version = providers.gradleProperty("version").get()
}

subprojects {
    repositories {
        mavenCentral()
    }
    
    plugins.withId("java") {
        extensions.configure<JavaPluginExtension>("java") {
            toolchain.languageVersion.set(JavaLanguageVersion.of(javaToolchain))
        }
        tasks.withType<JavaCompile>().configureEach {
            options.release.set(javaToolchain)
        }
    }
}

fun Project.isEsPluginModule(): Boolean =
    (findProperty("esPlugin") as? Boolean) == true

fun Project.pluginMeta(key: String): String =
    (findProperty(key) as? String)
        ?: error("Project ${path} must define `$key` (in its build.gradle.kts)")

val pluginModules = provider {
    subprojects.filter { it.isEsPluginModule() }
}

tasks.register("subModuleBuild") {
    description = "Build all subprojects under source/"
    group = "build"
    dependsOn(subprojects.map { it.tasks.matching { t -> t.name == "build" } })
}

/**
 * Build ONE classic Elasticsearch plugin zip (contains multiple jars).
 *
 * Classic plugin structure rules:
 * - plugin-descriptor.properties at zip root
 * - jars at zip root are on classpath (only those) :contentReference[oaicite:2]{index=2}
 */
val pluginZip = tasks.register<Zip>("pluginBuild") {
    group = "distribution"
    description = "Assemble a single Elasticsearch classic plugin zip from all esPlugin modules"

    dependsOn("subModuleBuild")

    archiveBaseName.set(bundleName)
    archiveVersion.set(project.version.toString())
    destinationDirectory.set(layout.buildDirectory.dir("distributions"))

    doFirst {
        val mods = pluginModules.get()
        if (mods.isEmpty()) error("No esPlugin modules found. Set ext[\"esPlugin\"]=true in module build.gradle.kts")
    }

    // Include plugin module jars
    pluginModules.get().forEach { pluginModule ->
        from(pluginModule.tasks.named("jar")) { into("") }
        
        // Include all runtime classpath files (this includes project dependencies automatically)
        val runtimeConfig = pluginModule.configurations.findByName("runtimeClasspath")
        if (runtimeConfig != null) {
            from(runtimeConfig) {
                into("")
                // Exclude Elasticsearch and Lucene jars (provided by ES runtime)
                exclude("**/elasticsearch-*.jar")
                exclude("**/lucene-core*.jar")
                exclude("**/lucene-*.jar")
            }
        }
    }

    // Generate plugin-descriptor.properties (classic) at root :contentReference[oaicite:3]{index=3}
    val descriptor = layout.buildDirectory.file("tmp/plugin-descriptor.properties")

    doLast {
        val mods = pluginModules.get()

        // In a single classic plugin zip, there is ONE plugin class entrypoint.
        // Pick the “main” plugin module by convention: the search plugin module, else first.
        val main = mods.find { it.path.contains(":source:search:") } ?: mods.first()

        val props = Properties().apply {
            setProperty("description", main.pluginMeta("pluginDescription"))
            setProperty("version", project.version.toString())
            setProperty("name", bundleName)
            setProperty("classname", main.pluginMeta("pluginClassname"))
            setProperty("elasticsearch.version", esVersion)
            setProperty("java.version", javaToolchain.toString())
        }

        val f = descriptor.get().asFile
        f.parentFile.mkdirs()
        f.writer().use { w -> props.store(w, "Elasticsearch plugin descriptor") }
    }

    from(descriptor) { into("") }
}

tasks.register<Exec>("dockerBuild") {
    group = "docker"
    description = "Build docker image with the plugin installed"
    dependsOn(pluginZip)

    val zipFile = pluginZip.get().archiveFile.get().asFile
    val zipPath = zipFile.relativeTo(rootDir).invariantSeparatorsPath
    val dockerfile = file("ci/Dockerfile")
    
    doFirst {
        if (!zipFile.exists()) {
            throw GradleException("Plugin ZIP not found: ${zipFile.absolutePath}")
        }
    }
    
    commandLine(
        "docker", "build",
        "-f", dockerfile.absolutePath,
        "--build-arg", "ES_VERSION=$esVersion",
        "--build-arg", "PLUGIN_ZIP=$zipPath",
        "-t", "es-plugin-lab:$esVersion",
        "."
    )
}

tasks.register<Exec>("dockerUp") {
    group = "docker"
    description = "Run docker-compose (build image if needed)"
    dependsOn("dockerBuild")
    val composeFile = file("ci/docker-compose.yml")
    environment("ES_VERSION", esVersion)
    workingDir = rootDir
    // Use environment variable that docker-compose will pick up
    commandLine("docker", "compose", "-f", composeFile.absolutePath, "up", "-d", "--force-recreate")
}

tasks.register<Exec>("dockerDown") {
    group = "docker"
    description = "Stop docker-compose services"
    val composeFile = file("ci/docker-compose.yml")
    environment("ES_VERSION", esVersion)
    commandLine("docker", "compose", "-f", composeFile.absolutePath, "down")
}

tasks.register<Exec>("dockerLogs") {
    group = "docker"
    description = "Show docker-compose logs"
    val composeFile = file("ci/docker-compose.yml")
    environment("ES_VERSION", esVersion)
    commandLine("docker", "compose", "-f", composeFile.absolutePath, "logs", "-f")
}

tasks.register("run") {
    group = "application"
    description = "One-command: Build plugin, build Docker image, and start Elasticsearch + Kibana"
    dependsOn("dockerUp")
    doLast {
        println("\n" + "=".repeat(60))
        println("✓ Plugin built and deployed!")
        println("✓ Elasticsearch is running at: http://localhost:9200")
        println("✓ Kibana is running at: http://localhost:5601")
        println("\nTo view logs: ./gradlew dockerLogs")
        println("To stop: ./gradlew dockerDown")
        println("=".repeat(60))
    }
}
