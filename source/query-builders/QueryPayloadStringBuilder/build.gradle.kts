plugins {
    java
}

dependencies {
    compileOnly("org.elasticsearch:elasticsearch:${rootProject.property("esVersion")}")
    compileOnly("org.apache.lucene:lucene-core:${rootProject.property("luceneVersion")}")
    implementation(project(":source:filters:XTypeTokenFilter"))
    testImplementation(platform("org.junit:junit-bom:5.10.2"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("org.assertj:assertj-core:3.25.3")
    testImplementation("org.apache.lucene:lucene-test-framework:${rootProject.property("luceneVersion")}")
}