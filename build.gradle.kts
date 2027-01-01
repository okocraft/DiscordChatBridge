import xyz.jpenilla.runpaper.task.RunServer
import xyz.jpenilla.runvelocity.task.RunVelocity

plugins {
    alias(libs.plugins.paperPlugin)
}

paperPlugin {
    paper(libs.platform.paper)
    paperDescriptor()
    jarName = "DiscordChatBridge-${project.version}"
}

tests {
    junit(libs.junit.bom)
    mockito(libs.mockito)
}

tasks.jar {
    // The shadow jar (the plugin jar) inherits this manifest.
    manifest {
        attributes(
            "Implementation-Title" to project.name,
            "Specification-Title" to project.name,
            "Specification-Version" to project.version,
            "Automatic-Module-Name" to project.group
        )
    }
}

repositories {
    mavenCentral()
    maven("https://raw.githubusercontent.com/ucchyocean/mvn-repo/master") {
        content { includeModule("com.github.ucchyocean", "LunaChat") }
    }
    maven(rootDir.resolve("libs")) {
        content { includeModule("net.okocraft.okochat", "okochat-legacy") }
    }
}

dependencies {
    // The jar also is a Velocity plugin (velocity-plugin.json).
    compileOnly(libs.platform.velocity)
    compileOnly(libs.luckperms)
    compileOnly(libs.lunachat) {
        // LunaChat already shades these metrics implementations into its own JAR.
        exclude(group = "org.bstats", module = "bstats-bukkit")
        exclude(group = "org.bstats", module = "bstats-bungeecord")
    }
    compileOnly(libs.okochat.legacy)
    compileOnly(libs.configurate.yaml)
    implementation(libs.jda) {
        exclude(group = "club.minnced", module = "opus-java")
        exclude(group = "com.google.code.gson", module = "gson")
        exclude(group = "org.slf4j", module = "slf4j-api")
    }
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.configurate.yaml)
    testImplementation(libs.platform.paper)
    testImplementation(libs.platform.velocity)
    testImplementation(libs.luckperms)
    testImplementation(libs.lunachat) {
        exclude(group = "org.bstats", module = "bstats-bukkit")
        exclude(group = "org.bstats", module = "bstats-bungeecord")
    }
}

val velocityPlugins = configurations.create("velocityPlugins")

dependencies {
    velocityPlugins(libs.okochat.legacy)
}

tasks {
    // plugin.yml is filled in by paper-plugin; the Velocity descriptor needs the same.
    processResources {
        val projectVersion = project.version.toString()
        inputs.property("velocityProjectVersion", projectVersion)
        filesMatching("velocity-plugin.json") {
            expand("projectVersion" to projectVersion)
        }
    }
    shadowJar {
        minimize()
        exclude("META-INF/*", "module-info.class")
        relocate("com.google.crypto", "net.okocraft.discordchatbridge.lib.crypto")
        relocate("com.google.errorprone", "net.okocraft.discordchatbridge.lib.errorprone")
        relocate("google.protobuf", "net.okocraft.discordchatbridge.lib.protobuf")
        relocate("net.dv8tion.jda", "net.okocraft.discordchatbridge.lib.jda")
        relocate("com.fasterxml", "net.okocraft.discordchatbridge.lib.fasterxml")
        relocate("com.iwebpp.crypto", "net.okocraft.discordchatbridge.lib.crypto")
        relocate("com.neovisionaries.ws", "net.okocraft.discordchatbridge.lib.ws")
        relocate("gnu.trove", "net.okocraft.discordchatbridge.lib.trove")
        relocate("javax.annotation", "net.okocraft.discordchatbridge.lib.javax.annotation")
        relocate("okhttp3", "net.okocraft.discordchatbridge.lib.okhttp3")
        relocate("okio", "net.okocraft.discordchatbridge.lib.okio")
        relocate("org.apache.commons", "net.okocraft.discordchatbridge.lib.commons")
        relocate("org.jetbrains", "net.okocraft.discordchatbridge.lib.jetbrains")
        relocate("org.intellij", "net.okocraft.discordchatbridge.lib.intellij")
        relocate("kotlin", "net.okocraft.discordchatbridge.lib.kotlin")
    }

    runServer {
        runDirectory = layout.projectDirectory.dir("run/paper")
        systemProperty("com.mojang.eula.agree", "true")
    }
    // The same jar is the Velocity plugin too: the task comes with the run-paper of paper-plugin (the same artifact).
    register<RunVelocity>("runVelocity") {
        group = "run paper"
        runDirectory = layout.projectDirectory.dir("run/velocity")
        velocityVersion(libs.versions.velocity.get())
        pluginJars(velocityPlugins)
    }
    register<RunServer>("runVelocityBackend") {
        description = "Run a Paper server without the plugin as the backend of runVelocity."
        runDirectory = layout.projectDirectory.dir("run/velocity-backend")
        minecraftVersion(libs.versions.paper.get().substringBefore(".build"))
        systemProperty("com.mojang.eula.agree", "true")
        // The lobby server in Velocity's default velocity.toml, which forwards no player info.
        args("--host", "127.0.0.1", "--port", "30066", "--online-mode", "false")
    }
}

tasks.processResources {
    // The loader downloads the same Configurate version that the plugin is compiled against.
    val configurateVersion = libs.versions.configurate.get()
    inputs.property("configurateVersion", configurateVersion)
    filesMatching("configurate-yaml-version.txt") {
        expand("version" to configurateVersion)
    }
}
