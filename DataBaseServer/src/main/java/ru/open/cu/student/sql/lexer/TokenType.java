package ru.open.cu.student.sql.lexer;

public enum TokenType {
    // single-char
    LPAREN, RPAREN, COMMA, SEMICOLON, STAR,

    // operators
    EQ, NEQ, LT, LTE, GT, GTE,

    // literals
    IDENT, NUMBER, STRING,

    // keywords
    CREATE, TABLE, INDEX, ON,
    INSERT, INTO, VALUES,
    SELECT, FROM, WHERE,
    AND, OR,

    EOF
}
