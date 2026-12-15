plugins {
    id("uxm.paper-plugin")
}

uxplima {
    slug = "chatdiscord"
}

dependencies {
    compileOnly(project(":api"))
    implementation(uxm.configurate.hocon)
    implementation(uxm.uxmlib.common)
    compileOnly(libs.jda)
}

tasks.shadowJar { archiveBaseName = "uxmChat-Discord" }
