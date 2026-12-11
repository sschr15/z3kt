@file:Suppress("NOTHING_TO_INLINE")
@file:OptIn(ExperimentalContracts::class)

package com.sschr15.z3kt

import com.microsoft.z3.*
import kotlin.contracts.ExperimentalContracts
import kotlin.contracts.ExperimentalExtendedContracts
import kotlin.contracts.InvocationKind
import kotlin.contracts.contract

/**
 * Run a block of code with a z3 context.
 */
public inline fun <R> z3(block: Context.() -> R): R {
    contract {
        callsInPlace(block, InvocationKind.EXACTLY_ONCE)
    }

    return Context().block()
}

/**
 * Run the z3 solver with a block of code. If satisfiable, return the model. Otherwise, return null.
 */
public inline fun Context.solve(throwIfUnsatisfiable: Boolean = false, block: Solver.() -> Unit): Model? {
    contract {
        callsInPlace(block, InvocationKind.EXACTLY_ONCE)
    }

    val solver = mkSolver()
    solver.block()
    return solver.check().let {
        when (it) {
            Status.SATISFIABLE -> solver.model
            Status.UNSATISFIABLE -> if (throwIfUnsatisfiable) throw IllegalStateException("Model is unsatisfiable") else null
            Status.UNKNOWN -> error("Solver failed to determine satisfiability")
            else -> error("Unexpected solver status: $it")
        }
    }
}

/**
 * Run the z3 optimizer with a block of code. If satisfiable, return the model. Otherwise, return null.
 */
public inline fun Context.optimize(vararg assumptions: Expr<BoolSort>, block: Optimize.() -> Unit): Model? {
    contract {
        callsInPlace(block, InvocationKind.EXACTLY_ONCE)
    }

    val opt = mkOptimize()
    opt.block()
    return opt.Check(*assumptions).let {
        when (it) {
            Status.SATISFIABLE -> opt.model
            Status.UNSATISFIABLE -> null
            Status.UNKNOWN -> error("Optimizer failed to determine satisfiability")
            else -> error("Unexpected solver status: $it")
        }
    }
}

/**
 * Evaluate the expression in the model.
 */
public inline operator fun <T : Sort> Model.get(expr: Expr<T>): Expr<T> =
    eval(expr, true)
