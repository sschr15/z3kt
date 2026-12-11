package com.sschr15.z3kt

import com.microsoft.z3.BoolSort
import com.microsoft.z3.Expr
import com.microsoft.z3.Optimize
import com.microsoft.z3.Solver

context(solver: Solver)
public operator fun Expr<BoolSort>.unaryPlus(): Unit = solver.add(this)

context(optimize: Optimize)
public operator fun Expr<BoolSort>.unaryPlus(): Unit = optimize.add(this)

public operator fun Solver.plusAssign(constraint: Expr<BoolSort>): Unit = add(constraint)
public operator fun Optimize.plusAssign(constraint: Expr<BoolSort>): Unit = add(constraint)
