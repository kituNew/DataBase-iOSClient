package ru.open.cu.student.sql.ast;

public record CompareExpr(String column, String op, Literal literal) implements Expr {
}
