package ru.open.cu.student.sql.ast;

import java.util.List;

public record SelectStmt(String tableName, boolean star, List<String> columns, Expr where) implements Statement {
}
