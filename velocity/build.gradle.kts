plugins {
    id("uxm.java")
    id("com.gradleup.shadow")
}

uxplima {
    javaRelease = 21
}

dependencies {
    implementation(project(":protocol"))
    implementation(uxm.uxmlib.network)
    implementation(uxm.uxmlib.redis)
    implementation(libs.lettuce)
    implementation(libs.bstats.velocity)
    compileOnly(libs.velocity.api)
    compileOnly(uxm.configurate.hocon)
    annotationProcessor(libs.velocity.api)

    testImplementation(uxm.configurate.hocon)
}

tasks.named<JavaCompile>("compileJava") {
    doLast {
        val generated = destinationDirectory.file("velocity-plugin.json").get().asFile
        if (generated.exists()) {
            generated.delete()
        }
    }
}

tasks.processResources {
    val props = mapOf("version" to project.version)
    inputs.properties(props)
    filesMatching("velocity-plugin.json") { expand(props) }
}

tasks.shadowJar {
    archiveBaseName = "uxmChat-Velocity"
    archiveClassifier = ""
    relocate("com.uxplima.uxmlib", "com.uxplima.chat.velocity.lib.uxmlib")
    relocate("org.bstats", "com.uxplima.chat.velocity.lib.bstats")
    relocate("io.lettuce", "com.uxplima.chat.velocity.lib.lettuce")
    relocate("io.netty", "com.uxplima.chat.velocity.lib.netty")
    relocate("reactor", "com.uxplima.chat.velocity.lib.reactor")
    relocate("org.reactivestreams", "com.uxplima.chat.velocity.lib.reactivestreams")
    relocate("redis.clients", "com.uxplima.chat.velocity.lib.redisclients")
    mergeServiceFiles()
    dependencies {
        exclude(dependency("org.slf4j:.*:.*"))
        exclude(dependency("net.kyori:.*:.*"))
        exclude(dependency("com.velocitypowered:.*:.*"))
        exclude(dependency("io.netty:netty-transport-native-.*:.*"))
        exclude(dependency("io.netty:netty-transport-classes-.*:.*"))
    }
}

tasks.jar { archiveClassifier = "thin" }

tasks.assemble { dependsOn(tasks.shadowJar) }
