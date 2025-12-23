package ru.open.cu.student.sql.ast;

public sealed interface Expr permits CompareExpr, AndExpr {
}
