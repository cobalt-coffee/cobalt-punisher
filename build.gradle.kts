import org.jooq.meta.jaxb.Property

plugins {
    `java-library`
    `maven-publish`
    alias(libs.plugins.run.paper)
    alias(libs.plugins.jooq.codegen)
    alias(libs.plugins.shadow)
    alias(libs.plugins.lombok)
    alias(libs.plugins.protobuf)
}

allprojects {
    apply(plugin = "java-library")
    apply(plugin = "maven-publish")
    apply(plugin = "io.freefair.lombok")

    group = "coffee.cobalt"
    version = "1.0"

    repositories {
        mavenLocal()
        mavenCentral()

        // PaperMC
        maven("https://repo.papermc.io/repository/maven-public/")

        // LiteBans API
        maven("https://jitpack.io") {
            content { includeGroup("com.gitlab.ruany") }
        }
    }

    dependencies {
        "compileOnly"(rootProject.libs.paper.api)
    }

    tasks {
        withType<JavaCompile> {
            options.encoding = Charsets.UTF_8.name()
            options.release = 25
        }

        withType<Javadoc>() {
            options.encoding = Charsets.UTF_8.name()
        }
    }
}

dependencies {
    api(project(":api"))

    compileOnly(libs.velocity.api)
    annotationProcessor(libs.velocity.api)
    compileOnly(libs.litebans.api)

    implementation(libs.cloud.core)
    implementation(libs.cloud.velocity)
    implementation(libs.cloud.minecraft.extras)

    implementation(libs.jooq)
    implementation(libs.hikari)
    implementation(libs.flyway.core)
    implementation(libs.flyway.postgresql)
    implementation(libs.flyway.mysql)
    implementation(libs.postgresql)
    implementation(libs.mariadb)

    implementation(libs.jedis)
    implementation(libs.protobuf.java)

    implementation(libs.configlib.yaml)
    compileOnly(libs.guice)

    jooqCodegen(libs.jooq.meta.extensions)
    jooqCodegen(libs.postgresql)
}

jooq {
    configuration {
        generator {
            database {
                name = "org.jooq.meta.extensions.ddl.DDLDatabase"

                properties.addAll(
                    listOf(
                        Property().withKey("scripts").withValue("build/jooq-ddl/*.sql"),
                        Property().withKey("sort").withValue("flyway"),
                        Property().withKey("defaultNameCase").withValue("lower"),
                        Property().withKey("unqualifiedSchema").withValue("public"),
                    )
                )
            }

            generate {
                isJavaTimeTypes = true
                isFluentSetters = true
            }

            target {
                packageName = "coffee.cobalt.punisher.common.storage.jooq"
                directory = layout.buildDirectory.dir("generated-src/jooq").get().asFile.path
            }
        }
    }
}

protobuf {
    protoc {
        artifact = libs.protobuf.protoc.get().toString()
    }
}

sourceSets {
    main {
        java.srcDir(layout.buildDirectory.dir("generated-src/jooq"))
    }
}

tasks {
    runServer {
        minecraftVersion("26.2")
    }

    val jooqDdl by registering(Sync::class) {
        from("src/main/resources/db/migration/common", "src/main/resources/db/migration/postgres")
        into(layout.buildDirectory.dir("jooq-ddl"))
    }

    jooqCodegen {
        dependsOn(jooqDdl)
        inputs.dir(layout.buildDirectory.dir("jooq-ddl"))
    }

    compileJava {
        dependsOn(jooqCodegen)
    }

    jar {
        archiveClassifier = "unshaded"
    }

    shadowJar {
        archiveFileName = "${rootProject.name}-${project.version}.jar"

        relocate("de.exlll.configlib", "coffee.cobalt.punisher.libs.configlib")
        relocate("org.yaml.snakeyaml", "coffee.cobalt.punisher.libs.snakeyaml")
        relocate("com.google.protobuf", "coffee.cobalt.punisher.libs.protobuf")

        relocate("org.incendo.cloud", "coffee.cobalt.punisher.libs.cloud")
        relocate("io.leangen.geantyref", "coffee.cobalt.punisher.libs.geantyref")

        // Pulled in by Jedis; both platforms ship their own Gson, so keep ours out of their way.
        relocate("com.google.gson", "coffee.cobalt.punisher.libs.gson")

        // JDBC drivers and Flyway's dialect modules are found through META-INF/services.
        // INCLUDE is required: with the default the transformer never sees the duplicate
        // service files and every dialect but the last one is dropped silently.
        duplicatesStrategy = DuplicatesStrategy.INCLUDE
        mergeServiceFiles()

        manifest {
            attributes["Implementation-Version"] = rootProject.version
            attributes["paperweight-mappings-namespace"] = "mojang"
        }
    }

    defaultTasks("build")
}