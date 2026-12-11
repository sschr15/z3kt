pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
    }
    
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

rootProject.name = "z3kt-base"

include("compiler-plugin")
include("gradle-plugin")
include("runtime-wrapper")
project(":runtime-wrapper").name = "z3kt"
