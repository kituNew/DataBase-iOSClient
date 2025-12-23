package ru.open.cu.student.sql.plan;

public sealed interface LogicalPlan permits LCreateTable, LInsert, LSelectRoot, LCreateIndex {
}
