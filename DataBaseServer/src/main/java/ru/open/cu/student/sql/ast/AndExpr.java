package ru.open.cu.student.sql.ast;

public record AndExpr(Expr left, Expr right) implements Expr {
}
