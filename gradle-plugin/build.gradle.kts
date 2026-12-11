plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.buildconfig)
    alias(libs.plugins.gradle.plugin)
}

java.toolchain.languageVersion = JavaLanguageVersion.of(17)

sourceSets {
    main {
        java.setSrcDirs(listOf("src"))
        resources.setSrcDirs(listOf("resources"))
    }
    test {
        java.setSrcDirs(listOf("test"))
        resources.setSrcDirs(listOf("testResources"))
    }
}

dependencies {
    implementation(libs.kotlin.gradle.plugin.api)
    testImplementation(libs.kotlin.test.junit5)
}

buildConfig {
    packageName(project.group.toString())

    buildConfigField("String", "KOTLIN_PLUGIN_ID", "\"${rootProject.group}\"")

    val pluginProject = project(":compiler-plugin")
    buildConfigField("String", "KOTLIN_PLUGIN_GROUP", "\"${pluginProject.group}\"")
    buildConfigField("String", "KOTLIN_PLUGIN_NAME", "\"${pluginProject.name}\"")
    buildConfigField("String", "KOTLIN_PLUGIN_VERSION", "\"${pluginProject.version}\"")

    val runtime = project(":z3kt")
    buildConfigField(
        type = "String",
        name = "RUNTIME_WRAPPER_COORDINATES",
        expression = "\"${runtime.group}:${runtime.name}:${runtime.version}\""
    )
}

gradlePlugin {
    plugins {
        create("Z3KtCompilerPlugin") {
            id = rootProject.group.toString()
            displayName = "Z3KtCompilerPlugin"
            description = "Z3KtCompilerPlugin"
            implementationClass = "com.sschr15.z3kt.gradle.Z3KtGradlePlugin"
        }
    }
}
