rootProject.name = "elastic-source"

fun includeRecursively(baseDir: File) {
    if (!baseDir.exists()) return

    baseDir.walkTopDown()
        .filter { it.isDirectory }
        .forEach { dir ->
            // Skip the base directory itself (e.g., "source")
            if (dir == baseDir) return@forEach

            val buildFile = File(dir, "build.gradle.kts")
            if (buildFile.exists()) {
                val rel = dir.relativeTo(rootDir).invariantSeparatorsPath
                val gradlePath = ":" + rel.split("/").joinToString(":")
                include(gradlePath)
                project(gradlePath).projectDir = dir
            }
        }
}

includeRecursively(file("source"))