package ru.open.cu.student.sql.plan.physical;

public sealed interface PhysicalPlan permits PCreateTable, PInsert, PSelectRoot, PCreateIndex {
}
