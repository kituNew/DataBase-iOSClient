package ru.open.cu.student.sql.plan;

public sealed interface LogicalNode permits LSeqScan, LFilter, LProject {
}
