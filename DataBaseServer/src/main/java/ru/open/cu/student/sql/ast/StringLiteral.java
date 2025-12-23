package ru.open.cu.student.sql.ast;

public record StringLiteral(String v) implements Literal {
    @Override public Object value() { return v; }
}
