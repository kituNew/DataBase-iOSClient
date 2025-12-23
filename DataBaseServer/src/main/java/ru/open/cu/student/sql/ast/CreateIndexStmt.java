package ru.open.cu.student.sql.ast;

public record CreateIndexStmt(String indexName, String tableName, String columnName) implements Statement {
}
