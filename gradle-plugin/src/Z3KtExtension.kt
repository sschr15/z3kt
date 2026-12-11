package com.sschr15.z3kt.gradle

import org.gradle.api.Project
import java.net.URI
import kotlin.io.path.absolute
import kotlin.io.path.createParentDirectories
import kotlin.io.path.div
import kotlin.io.path.exists
import kotlin.io.path.outputStream

const val CURRENT_Z3 = "5.4.1"

open class Z3KtExtension(private val project: Project) {
    val z3 by lazy {
        val arch = when (val arch = System.getProperty("os.arch")) {
            "x64", "x86_64", "amd64" -> "x64"
            "arm64", "aarch64" -> "arm64"
            else -> null
        }
        val os = System.getProperty("os.name").lowercase()
        val classifier = when {
            "win" in os -> if (arch == "x64") "win" else null
            "mac" in os -> if (arch == "arm64") "osx" else null
            else -> "linux"
        }

        val filename = if (arch != null && classifier != null) {
            "z3-$CURRENT_Z3-$classifier-$arch.jar"
        } else {
            project.logger.warn("Unable to get a compatible z3 jar with natives, using default")
            "z3-$CURRENT_Z3.jar"
        }
        val nativesUrl = "https://github.com/Z3Prover/z3/releases/download/z3-$CURRENT_Z3/$filename"
        val destination = project.gradle.gradleUserHomeDir.toPath() / "caches" / "z3kt" / filename
        val dep = project.files(destination.absolute())
        if (destination.exists()) return@lazy dep
        if (project.gradle.startParameter.isOffline) {
            project.logger.warn("Offline mode is enabled but natives are not downloaded!")
        } else {
            project.logger.lifecycle("Downloading $filename")
            destination.createParentDirectories()
            URI(nativesUrl).toURL().openConnection().getInputStream()
                .use { destination.outputStream().use(it::transferTo) }
        }

        dep
    }
}
