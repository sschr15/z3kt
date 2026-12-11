plugins {
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.node.gradle) apply false
    alias(libs.plugins.buildconfig) apply false
    `maven-publish`
}

val snapshots = System.getenv("MAVEN_SNAPSHOTS")?.equals("true", ignoreCase = true) ?: false

allprojects {
    apply(plugin = "maven-publish")
    group = "com.sschr15.z3kt"
    version = "0.1.0" + if (snapshots) "-SNAPSHOT" else ""
}

subprojects {
    publishing {
        repositories {
            mavenLocal()
            System.getenv("MAVEN_URL")?.let { maven ->
                maven(maven) {
                    credentials { 
                        username = System.getenv("MAVEN_USERNAME")
                        password = System.getenv("MAVEN_PASSWORD")
                    }
                }
            }
        }
    }
}
