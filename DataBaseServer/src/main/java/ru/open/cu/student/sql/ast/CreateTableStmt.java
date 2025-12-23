package ru.open.cu.student.sql.ast;

import java.util.List;

public record CreateTableStmt(String tableName, List<ColumnSpec> columns) implements Statement {
    public record ColumnSpec(String name, String typeName) {}
}
