package ru.open.cu.student.sql.ast;

public record LongLiteral(long v) implements Literal {
    @Override public Object value() { return v; }
}
