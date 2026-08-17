tasks {
    jar {
        archiveFileName = "${rootProject.name}-api-${project.version}.jar"

        manifest {
            attributes["Implementation-Version"] = rootProject.version
            attributes["paperweight-mappings-namespace"] = "mojang"
        }
    }
}
