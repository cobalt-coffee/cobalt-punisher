base {
    archivesName = "${rootProject.name}-api"
}

dependencies {
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    testRuntimeOnly(libs.paper.api)
}

tasks {
    test {
        useJUnitPlatform()
    }

    jar {
        manifest {
            attributes["Implementation-Version"] = rootProject.version
            attributes["paperweight-mappings-namespace"] = "mojang"
        }
    }

    javadoc {
        (options as StandardJavadocDocletOptions).apply {
            links("https://docs.oracle.com/en/java/javase/25/docs/api/")
            addBooleanOption("Xdoclint:-missing", true)
        }
    }

}

java {
    withSourcesJar()
    withJavadocJar()
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            artifactId = base.archivesName.get()
            System.getenv("GITHUB_RUN_NUMBER")?.let {
                version = "${project.version}.$it"
            }
            from(components["java"])
        }
    }

    repositories {
        maven {
            name = "reposilite"
            url = uri("https://repo.mio-entertainment.com/public")
            credentials {
                username = System.getenv("REPOSILITE_USERNAME")
                password = System.getenv("REPOSILITE_PASSWORD")
            }
        }
    }
}
