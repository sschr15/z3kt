import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation

plugins {
    alias(libs.plugins.kotlin.jvm)
    `java-library`
}

java.toolchain.languageVersion = JavaLanguageVersion.of(8)

kotlin {
    explicitApi()

    @OptIn(ExperimentalAbiValidation::class)
    abiValidation()
}

dependencies {
    api(rootProject.files("z3-5.4.1.jar"))
}

//tasks.jar {
//    from(configurations.runtimeClasspath.get().map { if (it.isDirectory) it else zipTree(it) })
//}

publishing {
    publications {
        create("maven", MavenPublication::class) {
            from(components["kotlin"])
            artifact(tasks.kotlinSourcesJar) {
                classifier = "sources"
            }
        }
    }
}
