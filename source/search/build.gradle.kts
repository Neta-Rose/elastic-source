plugins {
    java
}

ext["esPlugin"] = true
ext["pluginDescription"] = "Elasticsearch plugin lab for custom analysis and search components"
ext["pluginClassname"] = "org.example.ElasticSourcePlugin"

dependencies {
    // Use ES as compileOnly: you don't bundle ES jars into your plugin
    compileOnly("org.elasticsearch:elasticsearch:${rootProject.property("esVersion")}")
    compileOnly("org.apache.lucene:lucene-core:9.11.1")
    
    // Include the filter module as a dependency (will be packaged in the plugin zip)
    implementation(project(":source:filters:XTypeTokenFilter"))
    implementation(project(":source:query-builders:QueryPayloadStringBuilder"))
    
    testImplementation(platform("org.junit:junit-bom:5.10.2"))
    testImplementation("org.junit.jupiter:junit-jupiter")
}

tasks.test {
    useJUnitPlatform()
}

