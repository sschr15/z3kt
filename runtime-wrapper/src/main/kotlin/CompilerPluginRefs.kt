package com.sschr15.z3kt

import com.microsoft.z3.ArithSort
import com.microsoft.z3.Expr
import com.microsoft.z3.Optimize
import com.microsoft.z3.Solver

/**
 * Add constraints for this solver. Each should be a full expression, or either of `true` or `false`.
 */
public external fun Solver.add(vararg checks: Boolean)

/**
 * Add constraints for this optimizer. Each should be a full expression, or either of `true` or `false`.
 */
public external fun Optimize.add(vararg checks: Boolean)

/**
 * Add a constraint for this solver. Each should be a full expression, or either of `true` or `false`.
 */
context(solver: Solver)
public external operator fun Boolean.unaryPlus()

/**
 * Add a constraint for this optimizer. Each should be a full expression, or either of `true` or `false`.
 */
context(optimize: Optimize)
public external operator fun Boolean.unaryPlus()

/**
 * Add a constraint for this solver. Each should be a full expression, or either of `true` or `false`.
 */
public external operator fun Solver.plusAssign(constraint: Boolean)

/**
 * Add a constraint for this optimizer. Each should be a full expression, or either of `true` or `false`.
 */
public external operator fun Optimize.plusAssign(constraint: Boolean)

/**
 * Compare this expression to a constant. This should only be used in [Solver.add] and [Optimize.add].
 */
public external operator fun <T : ArithSort> Expr<T>.compareTo(number: Int): Int

/**
 * Compare this expression to a constant. This should only be used in [Solver.add] and [Optimize.add].
 */
public external operator fun <T : ArithSort> Int.compareTo(number: Expr<T>): Int

/**
 * Compare this expression to a constant. This should only be used in [Solver.add] and [Optimize.add].
 */
public external operator fun <T : ArithSort> Expr<T>.compareTo(number: Long): Int

/**
 * Compare this expression to a constant. This should only be used in [Solver.add] and [Optimize.add].
 */
public external operator fun <T : ArithSort> Long.compareTo(number: Expr<T>): Int
