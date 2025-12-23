package ru.open.cu.student.sql.semantic;

public sealed interface QueryTree permits QTCreateTable, QTInsert, QTSelect, QTCreateIndex {
}
