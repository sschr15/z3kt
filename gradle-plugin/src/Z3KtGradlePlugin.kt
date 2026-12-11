package com.sschr15.z3kt.gradle

import com.sschr15.z3kt.BuildConfig
import org.gradle.api.Project
import org.gradle.api.artifacts.DependencyResolutionListener
import org.gradle.api.artifacts.ResolvableDependencies
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.JavaExec
import org.jetbrains.kotlin.gradle.plugin.KotlinCompilation
import org.jetbrains.kotlin.gradle.plugin.KotlinCompilerPluginSupportPlugin
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType
import org.jetbrains.kotlin.gradle.plugin.SubpluginArtifact
import org.jetbrains.kotlin.gradle.plugin.SubpluginOption
import java.net.URI
import java.net.URL
import kotlin.io.path.Path
import kotlin.io.path.createParentDirectories
import kotlin.io.path.div
import kotlin.io.path.exists
import kotlin.io.path.inputStream
import kotlin.io.path.outputStream

@Suppress("unused") // Used via reflection.
class Z3KtGradlePlugin : KotlinCompilerPluginSupportPlugin {
    override fun isApplicable(kotlinCompilation: KotlinCompilation<*>): Boolean = true

    override fun applyToCompilation(kotlinCompilation: KotlinCompilation<*>): Provider<List<SubpluginOption>> {
        val ret = kotlinCompilation.target.project.provider<List<SubpluginOption>> { emptyList() }

        kotlinCompilation.defaultSourceSet.dependencies { 
            implementation(BuildConfig.RUNTIME_WRAPPER_COORDINATES)
//            implementation(Z3Dependency(classifier, arch, destination))
        }

        return ret
    }

    override fun getCompilerPluginId(): String = BuildConfig.KOTLIN_PLUGIN_ID

    override fun getPluginArtifact(): SubpluginArtifact = SubpluginArtifact(
        groupId = BuildConfig.KOTLIN_PLUGIN_GROUP,
        artifactId = BuildConfig.KOTLIN_PLUGIN_NAME,
        version = BuildConfig.KOTLIN_PLUGIN_VERSION,
    )

    override fun apply(target: Project) {
        target.extensions.create("z3kt", Z3KtExtension::class.java, target)

//        target.afterEvaluate {
//            it.dependencies.add("implementation", Z3Dependency(classifier, arch, destination))
//            it.dependencies.add("implementation", "com.sschr15.z3kt:z3kt:${BuildConfig.KOTLIN_PLUGIN_VERSION}")
//        }
    }
}
