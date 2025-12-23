package ru.open.cu.student.sql.semantic;

public sealed interface Predicate permits PredCompare, PredAnd {
}
