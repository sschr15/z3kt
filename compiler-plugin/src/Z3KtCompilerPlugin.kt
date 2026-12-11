package com.sschr15.z3kt.plugin

import com.sschr15.z3kt.BuildConfig
import org.jetbrains.kotlin.K1Deprecation
import org.jetbrains.kotlin.backend.common.extensions.IrGenerationExtension
import org.jetbrains.kotlin.compiler.plugin.CompilerPluginRegistrar
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.fir.extensions.FirExtensionRegistrar
import org.jetbrains.kotlin.resolve.diagnostics.DiagnosticSuppressor

class Z3KtCompilerPlugin : CompilerPluginRegistrar() {
    override val pluginId = BuildConfig.KOTLIN_PLUGIN_ID
    override val supportsK2 = true

    override fun ExtensionStorage.registerExtensions(configuration: CompilerConfiguration) {
        IrGenerationExtension.registerExtension(Z3BlockLocater)
    }
}
