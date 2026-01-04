plugins {
    java
}

// This is a library module, not the main plugin entrypoint
// The main plugin entrypoint is in :source:search

dependencies {
    compileOnly("org.elasticsearch:elasticsearch:${rootProject.property("esVersion")}")
    compileOnly("org.apache.lucene:lucene-core:9.11.1") // ES 8.15 uses Lucene 9.11.x (verify your exact patch)
    testImplementation(platform("org.junit:junit-bom:5.10.2"))
    testImplementation("org.junit.jupiter:junit-jupiter")
}

tasks.test {
    useJUnitPlatform()
}
