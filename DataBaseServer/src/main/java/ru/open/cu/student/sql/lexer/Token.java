package ru.open.cu.student.sql.lexer;

public record Token(TokenType type, String lexeme, int pos) {
    @Override
    public String toString() {
        return type + "('" + lexeme + "')@" + pos;
    }
}
