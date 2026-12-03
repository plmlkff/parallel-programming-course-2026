plugins {
    application
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

sourceSets {
    main {
        java.setSrcDirs(listOf("student-java/src", "student-java/mock/src"))
    }
}

application {
    mainClass = "lab3.stage1.Stage1"
}

tasks.run {
    workingDir("student-java")
}
