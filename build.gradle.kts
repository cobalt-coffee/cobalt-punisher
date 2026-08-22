import org.jooq.meta.jaxb.Property

plugins {
    `java-library`
    `maven-publish`
    alias(libs.plugins.run.paper)
    alias(libs.plugins.jooq.codegen)
    alias(libs.plugins.shadow)
}

allprojects {
    apply(plugin = "java-library")
    apply(plugin = "maven-publish")

    group = "coffee.cobalt"
    version = "1.0"

    repositories {
        mavenLocal()
        mavenCentral()

        // PaperMC
        maven("https://repo.papermc.io/repository/maven-public/")

        // InvUI
        maven("https://repo.xenondevs.xyz/releases")
    }

    dependencies {
        "compileOnly"(rootProject.libs.paper.api)

        "compileOnly"(rootProject.libs.lombok)
        "annotationProcessor"(rootProject.libs.lombok)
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
    compileOnly(libs.invui)

    compileOnly(libs.velocity.api)
    annotationProcessor(libs.velocity.api)

    compileOnly(libs.cloud.core)
    compileOnly(libs.cloud.paper)
    compileOnly(libs.cloud.minecraft.extras)
    compileOnly(libs.cloud.annotations)
    annotationProcessor(libs.cloud.annotations)

    // Persistence — bundled like configlib, the proxy cannot fetch these at runtime
    implementation(libs.jooq)
    implementation(libs.hikari)
    implementation(libs.flyway.core)
    implementation(libs.flyway.postgresql)
    implementation(libs.flyway.mysql)
    implementation(libs.postgresql)
    implementation(libs.mariadb)

    // Redis — bundled for the same reason as the persistence stack
    implementation(libs.jedis)

    // Velocity has no library loader, so configlib travels inside the jar for both platforms
    implementation(libs.configlib.yaml)
    compileOnly(libs.guice)

    jooqCodegen(libs.jooq.meta.extensions)
    jooqCodegen(libs.postgresql)
}

jooq {
    configuration {
        generator {
            database {
                // Generate from the Flyway migration scripts instead of a live connection.
                // Swap for org.jooq.meta.postgres.PostgresDatabase + a jdbc {} block to read a real database.
                name = "org.jooq.meta.extensions.ddl.DDLDatabase"

                properties.addAll(
                    listOf(
                        // Merged by the jooqDdl task from common/ + h2/ (the canonical dialect for codegen);
                        // the other dialect directories must stay in sync with h2/.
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
        // postgres/ is the canonical dialect for codegen; mysql/ must stay in sync with it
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