package com.sschr15.z3kt.plugin

import org.jetbrains.kotlin.backend.common.extensions.IrGenerationExtension
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.backend.common.lower.createIrBuilder
import org.jetbrains.kotlin.backend.jvm.JvmIrTypeSystemContext
import org.jetbrains.kotlin.ir.InternalSymbolFinderAPI
import org.jetbrains.kotlin.ir.IrBuiltIns
import org.jetbrains.kotlin.ir.IrElement
import org.jetbrains.kotlin.ir.builders.irCall
import org.jetbrains.kotlin.ir.classSymbol
import org.jetbrains.kotlin.ir.declarations.IrDeclarationOrigin
import org.jetbrains.kotlin.ir.declarations.IrFunction
import org.jetbrains.kotlin.ir.declarations.IrModuleFragment
import org.jetbrains.kotlin.ir.declarations.IrTypeParametersContainer
import org.jetbrains.kotlin.ir.expressions.IrBlockBody
import org.jetbrains.kotlin.ir.expressions.IrCall
import org.jetbrains.kotlin.ir.expressions.IrConst
import org.jetbrains.kotlin.ir.expressions.IrElseBranch
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.expressions.IrFunctionExpression
import org.jetbrains.kotlin.ir.expressions.IrFunctionReference
import org.jetbrains.kotlin.ir.expressions.IrStatementOriginImpl
import org.jetbrains.kotlin.ir.expressions.IrVararg
import org.jetbrains.kotlin.ir.expressions.IrWhen
import org.jetbrains.kotlin.ir.expressions.impl.IrCallImpl
import org.jetbrains.kotlin.ir.expressions.impl.IrGetValueImpl
import org.jetbrains.kotlin.ir.expressions.impl.IrVarargImpl
import org.jetbrains.kotlin.ir.expressions.isUnchanging
import org.jetbrains.kotlin.ir.extensionReceiverType
import org.jetbrains.kotlin.ir.functionSymbol
import org.jetbrains.kotlin.ir.functionSymbols
import org.jetbrains.kotlin.ir.symbols.IrFunctionSymbol
import org.jetbrains.kotlin.ir.symbols.IrSimpleFunctionSymbol
import org.jetbrains.kotlin.ir.types.IrTypeSystemContext
import org.jetbrains.kotlin.ir.types.IrTypeSystemContextImpl
import org.jetbrains.kotlin.ir.types.classOrFail
import org.jetbrains.kotlin.ir.types.typeWith
import org.jetbrains.kotlin.ir.util.eraseTypeParameters
import org.jetbrains.kotlin.ir.util.getArrayElementType
import org.jetbrains.kotlin.ir.util.hasTopLevelEqualFqName
import org.jetbrains.kotlin.ir.util.isIntegerConst
import org.jetbrains.kotlin.ir.util.isSubtypeOf
import org.jetbrains.kotlin.ir.util.isSubtypeOfClass
import org.jetbrains.kotlin.ir.util.remapTypeParameters
import org.jetbrains.kotlin.ir.util.transformFlat
import org.jetbrains.kotlin.ir.visitors.IrTransformer
import org.jetbrains.kotlin.ir.visitors.IrVisitor
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name
import java.util.function.Function

object Z3BlockLocater : IrGenerationExtension, IrVisitor<Unit, Z3BlockLocater.Data>() {
    data class Data(val ctx: IrPluginContext, val typeSystem: IrTypeSystemContext = JvmIrTypeSystemContext(ctx.irBuiltIns), val z3ContextParameter: IrExpression? = null)

    val z3 = FqName("com.microsoft.z3")

    val add = CallableId(FqName("com.sschr15.z3kt"), Name.identifier("add"))
    val plusAssign = CallableId(FqName("com.sschr15.z3kt"), Name.identifier("plusAssign"))
    val unaryPlus = CallableId(FqName("com.sschr15.z3kt"), Name.identifier("unaryPlus"))

    val solverAdd = CallableId(ClassId(z3, Name.identifier("Solver")), Name.identifier("add"))

    val context = ClassId(z3, Name.identifier("Context"))
    val mkITE = CallableId(context, Name.identifier("mkITE"))

    val boolexpr = ClassId(z3, Name.identifier("BoolExpr"))
    val not = CallableId(context, Name.identifier("mkNot"))
    val binaryFunctions = listOf(
        "and", "or", "eq",
        "lt", "le", "gt", "ge"
    ).associateWith { CallableId(FqName("com.sschr15.z3kt"), Name.identifier(it)) }

    override fun generate(moduleFragment: IrModuleFragment, pluginContext: IrPluginContext) {
        moduleFragment.acceptChildren(this, Data(pluginContext))
    }

    override fun visitElement(element: IrElement, data: Data) {
        element.acceptChildren(this, data)
    }

    override fun visitCall(expression: IrCall, data: Data) {
        val function = expression.symbol.owner
        if (function.hasTopLevelEqualFqName("com.sschr15.z3kt", "z3")) {
            return visitZ3(expression, data)
        }
        if (!function.isExternal) return super.visitCall(expression, data)
        context(data.ctx.irBuiltIns) {
            return modifyExpression(expression, data)
        }
    }

    private val Z3_PLUGIN_CONTEXT by IrStatementOriginImpl

    private fun visitZ3(expression: IrCall, data: Data) {
        val block = expression.arguments.single()
        if (block !is IrFunctionExpression) return super.visitCall(expression, data)
        return super.visitCall(expression, data.copy(z3ContextParameter = IrGetValueImpl(
            expression.startOffset, expression.endOffset,
            block.function.parameters.single().symbol,
            origin = Z3_PLUGIN_CONTEXT
        )))
    }

    context(builtins: IrBuiltIns)
    private fun modifyExpression(expression: IrCall, data: Data) {
        val addFunctions = data.ctx.finderForBuiltins().findFunctions(add)
            .filter { !it.owner.isExternal }
        val matchingFunction = addFunctions.firstOrNull { it.owner.extensionReceiverType == expression.symbol.owner.extensionReceiverType }
            ?: data.ctx.finderForBuiltins().findFunctions(solverAdd).single()
        val originalSymbol = expression.symbol
        expression.symbol = matchingFunction
        expression.arguments.transformFlat { replaceBooleanWithBoolExpr(it, expression.symbol.owner, data) }
        if (originalSymbol in plusAssign.functionSymbols().value || originalSymbol in unaryPlus.functionSymbols().value) {
            val type = expression.symbol.owner.parameters[1].varargElementType!!
            val vararg = expression.arguments[1]?.let { IrVarargImpl(it.startOffset, it.endOffset, builtins.arrayClass.typeWith(type), type, listOf(it)) }
            expression.arguments[1] = vararg
        }
    }

    context(builtins: IrBuiltIns)
    private fun context(name: String): IrSimpleFunctionSymbol = CallableId(context, Name.identifier(name)).functionSymbol().value

    context(builtins: IrBuiltIns)
    private fun replaceBooleanWithBoolExpr(arg: IrExpression?, argHolder: IrTypeParametersContainer, data: Data): List<IrExpression>? {
        if (arg == null) return null
        if (arg is IrVararg) {
            arg.elements.transformFlat { replaceBooleanWithBoolExpr(it as? IrExpression, argHolder, data) }
            val boolExpr = boolexpr.classSymbol().typeWith()
            arg.type = data.ctx.irBuiltIns.arrayClass.typeWith(boolExpr)
            arg.varargElementType = boolExpr
        }
        if (arg is IrWhen) {
            // this is cursed
            val ite = mkITE.functionSymbol().value
            data.ctx.irBuiltIns.createIrBuilder(ite, arg.startOffset, arg.endOffset).apply {
                var current: IrCall? = null
                for (branch in arg.branches) {
                    if (branch !is IrElseBranch) {
                        val new = irCall(ite).apply {
                            arguments[0] = data.z3ContextParameter
                            arguments[1] = replaceBooleanWithBoolExpr(branch.condition, argHolder, data)?.single()
                                ?: branch.condition
                            arguments[2] = replaceBooleanWithBoolExpr(branch.result, argHolder, data)?.single()
                        }
                        if (current != null) {
                            current.arguments[3] = new
                        }
                        current = new
                    } else {
                        check(current != null)
                        current.arguments[3] = replaceBooleanWithBoolExpr(branch.result, argHolder, data)?.single()
                    }
                }
                check(current != null)
                return listOf(current)
            }
        }
        if (arg is IrConst) {
            val symbol = when (arg.value) {
                true -> context("mkTrue")
                false -> context("mkFalse")
                is Int, is Long -> return null
                else -> error("Unexpected constant ${arg.value}")
            }
            return listOf(IrCallImpl(arg.startOffset, arg.endOffset, boolexpr.classSymbol().typeWith(), symbol, origin = Z3_PLUGIN_CONTEXT).apply {
                arguments[0] = data.z3ContextParameter
            })
        }
        if (arg !is IrCall) return null
        when (arg.symbol) {
            builtins.booleanNotSymbol -> {
                arg.symbol = not.functionSymbol().value
                arg.arguments.transformFlat { replaceBooleanWithBoolExpr(it, argHolder, data) }
            }
            builtins.andandSymbol, builtins.ororSymbol, builtins.eqeqSymbol -> {
                val name = arg.symbol.owner.name.identifier.let { it.substring(0..<(it.length / 2)) }
                val function = binaryFunctions[name.lowercase()] ?: error(name)
                arg.symbol = function.functionSymbols().value
                    .filter { it.owner.parameters.size == arg.arguments.size + 1 }
                    .first { it.owner.parameters.drop(1).mapIndexed { i, parameter -> arg.arguments[i]?.type?.isSubtypeOfClass(parameter.type.classOrFail) == true }.all { b -> b } }
                if (name != "eq") arg.arguments.transformFlat { replaceBooleanWithBoolExpr(it, argHolder, data) }
            }
            else -> {
                val replacement = when (val name = arg.symbol.owner.name.identifierOrNullIfSpecial) {
                    "less", "greater" -> "${name.first()}t"
                    "lessOrEqual", "greaterOrEqual" -> "${name.first()}e"
                    else -> return null
                }
                val function = binaryFunctions[replacement] ?: error(replacement)

                if (arg.arguments[1]!!.isIntegerConst(0)) {
                    // extract the real arguments
                    val compareTo = arg.arguments[0] as IrCall
                    assert(compareTo.symbol.owner.name.identifier == "compareTo")
                    arg.arguments.clear()
                    arg.arguments.addAll(compareTo.arguments)
                }

                arg.symbol = function.functionSymbols().value.filter {
                    it.owner.parameters.drop(1)
                        .mapIndexed { i, parameter ->
                            arg.arguments[i]?.type?.isSubtypeOfClass(parameter.type.classOrFail) == true
                        }
                        .all { b -> b }
                }.first() //TODO proper implementation for bitvec and things
            }
        }

        arg.arguments.add(0, data.z3ContextParameter)

        return listOf(arg)
    }
}
