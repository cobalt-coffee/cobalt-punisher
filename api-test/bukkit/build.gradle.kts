base {
    archivesName = "${rootProject.name}-api-test-bukkit"
}

repositories {
    maven("https://maven.maxhenkel.de/repository/public")
}

dependencies {
    compileOnly(project(":api"))
    compileOnly(libs.voicechat.api)
}
