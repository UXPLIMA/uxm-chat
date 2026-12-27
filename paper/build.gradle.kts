plugins {
    id("uxm.paper-plugin")
}

uxplima {
    slug = "chat"
}

repositories {
    maven("https://repo.extendedclip.com/releases/")
    maven("https://repo.opencollab.dev/main/")
}

dependencies {
    api(project(":api"))
    implementation(project(":protocol"))

    implementation(uxm.uxmlib.common)
    implementation(uxm.uxmlib.command)
    implementation(uxm.uxmlib.item)
    implementation(uxm.uxmlib.gui)
    implementation(uxm.uxmlib.menu)
    implementation(uxm.uxmlib.bedrock)
    implementation(uxm.uxmlib.storage)
    implementation(uxm.uxmlib.condition)
    implementation(uxm.uxmlib.integration)
    implementation(uxm.uxmlib.network)
    implementation(uxm.uxmlib.pipeline)
    implementation(uxm.uxmlib.nametags)
    implementation(uxm.configurate.hocon)
    implementation(uxm.bstats.bukkit)

    compileOnly(libs.luckperms.api)
    compileOnly(uxm.placeholderapi)
    compileOnly(libs.floodgate.api)
    implementation(libs.lettuce)
    compileOnly(libs.netty.transport)

    testImplementation(uxm.uxmlib.storage.testing)
}

tasks.shadowJar {
    archiveBaseName = "uxmChat"
    manifest { attributes("paperweight-mappings-namespace" to "mojang") }
    relocate("io.lettuce", "com.uxplima.chat.libs.lettuce")
    relocate("io.netty.resolver.dns", "com.uxplima.chat.libs.netty.resolver.dns")
    relocate("io.netty.handler.codec.dns", "com.uxplima.chat.libs.netty.handler.codec.dns")
    relocate("redis.clients.authentication", "com.uxplima.chat.libs.redisauth")
    relocate("rebindAddress", "com.uxplima.chat.libs.rebindAddress")
    dependencies {
        exclude(dependency("io.netty:netty-(?!resolver-dns|codec-dns).*:.*"))
        exclude(dependency("io.projectreactor:.*:.*"))
        exclude(dependency("org.reactivestreams:.*:.*"))
    }
}

tasks.withType<JavaCompile>().configureEach { options.compilerArgs.add("-Xlint:-classfile") }
