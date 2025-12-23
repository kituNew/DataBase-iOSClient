package ru.open.cu.student.sql.plan.physical;

public sealed interface PhysicalNode permits PSeqScan, PIndexScan, PFilter, PProject {
}
