package ru.open.cu.student.sql.ast;

public sealed interface Literal permits LongLiteral, StringLiteral {
    Object value();
}
