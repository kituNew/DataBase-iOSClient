package ru.open.cu.student.sql.ast;

import java.util.List;

public record InsertStmt(String tableName, List<Literal> values) implements Statement {
}
