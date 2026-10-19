base {
    archivesName = "${rootProject.name}-api-test-velocity"
}

dependencies {
    compileOnly(project(":api"))
    compileOnly(libs.velocity.api)
    annotationProcessor(libs.velocity.api)
}
