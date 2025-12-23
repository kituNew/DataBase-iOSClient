package ru.open.cu.student.sql.ast;

public sealed interface Statement permits CreateTableStmt, InsertStmt, SelectStmt, CreateIndexStmt {
}
