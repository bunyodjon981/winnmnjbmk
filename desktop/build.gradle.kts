plugins {
    id("java")
    id("application")
}

java {
    sourceCompatibility = JavaVersion.VERSION_1_8
    targetCompatibility = JavaVersion.VERSION_1_8
}

application {
    mainClass.set("com.dostarena.desktop.DostArenaDesktopApp")
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    if (JavaVersion.current().isJava9Compatible) {
        options.release.set(8)
    }
}

tasks.jar {
    manifest {
        attributes["Main-Class"] = "com.dostarena.desktop.DostArenaDesktopApp"
    }
    archiveBaseName.set("DostArenaDesktop")
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
