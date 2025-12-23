package ru.open.cu.student.sql.lexer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class SqlLexer {

    private static final Map<String, TokenType> KEYWORDS = new HashMap<>();
    static {
        KEYWORDS.put("CREATE", TokenType.CREATE);
        KEYWORDS.put("TABLE", TokenType.TABLE);
        KEYWORDS.put("INDEX", TokenType.INDEX);
        KEYWORDS.put("ON", TokenType.ON);
        KEYWORDS.put("INSERT", TokenType.INSERT);
        KEYWORDS.put("INTO", TokenType.INTO);
        KEYWORDS.put("VALUES", TokenType.VALUES);
        KEYWORDS.put("SELECT", TokenType.SELECT);
        KEYWORDS.put("FROM", TokenType.FROM);
        KEYWORDS.put("WHERE", TokenType.WHERE);
        KEYWORDS.put("AND", TokenType.AND);
        KEYWORDS.put("OR", TokenType.OR);
    }

    public List<Token> tokenize(String sql) {
        List<Token> out = new ArrayList<>();
        int i = 0;
        while (i < sql.length()) {
            char c = sql.charAt(i);
            if (Character.isWhitespace(c)) { i++; continue; }

            int pos = i;
            switch (c) {
                case '(' -> { out.add(new Token(TokenType.LPAREN, "(", pos)); i++; continue; }
                case ')' -> { out.add(new Token(TokenType.RPAREN, ")", pos)); i++; continue; }
                case ',' -> { out.add(new Token(TokenType.COMMA, ",", pos)); i++; continue; }
                case ';' -> { out.add(new Token(TokenType.SEMICOLON, ";", pos)); i++; continue; }
                case '*' -> { out.add(new Token(TokenType.STAR, "*", pos)); i++; continue; }
                case '=' -> { out.add(new Token(TokenType.EQ, "=", pos)); i++; continue; }
                case '<' -> {
                    if (i + 1 < sql.length() && sql.charAt(i + 1) == '=') { out.add(new Token(TokenType.LTE, "<=", pos)); i += 2; }
                    else if (i + 1 < sql.length() && sql.charAt(i + 1) == '>') { out.add(new Token(TokenType.NEQ, "<>", pos)); i += 2; }
                    else { out.add(new Token(TokenType.LT, "<", pos)); i++; }
                    continue;
                }
                case '>' -> {
                    if (i + 1 < sql.length() && sql.charAt(i + 1) == '=') { out.add(new Token(TokenType.GTE, ">=", pos)); i += 2; }
                    else { out.add(new Token(TokenType.GT, ">", pos)); i++; }
                    continue;
                }
                case '!' -> {
                    if (i + 1 < sql.length() && sql.charAt(i + 1) == '=') { out.add(new Token(TokenType.NEQ, "!=", pos)); i += 2; continue; }
                    throw error(pos, "Unexpected '!'");
                }
                case '\'' -> {
                    int j = i + 1;
                    StringBuilder sb = new StringBuilder();
                    while (j < sql.length()) {
                        char ch = sql.charAt(j);
                        if (ch == '\\' && j + 1 < sql.length()) {
                            char next = sql.charAt(j + 1);
                            sb.append(next);
                            j += 2;
                            continue;
                        }
                        if (ch == '\'') break;
                        sb.append(ch);
                        j++;
                    }
                    if (j >= sql.length() || sql.charAt(j) != '\'') {
                        throw error(pos, "Unterminated string literal");
                    }
                    out.add(new Token(TokenType.STRING, sb.toString(), pos));
                    i = j + 1;
                    continue;
                }
                default -> {
                    if (Character.isDigit(c)) {
                        int j = i + 1;
                        while (j < sql.length() && Character.isDigit(sql.charAt(j))) j++;
                        out.add(new Token(TokenType.NUMBER, sql.substring(i, j), pos));
                        i = j;
                        continue;
                    }
                    if (isIdentStart(c)) {
                        int j = i + 1;
                        while (j < sql.length() && isIdentPart(sql.charAt(j))) j++;
                        String ident = sql.substring(i, j);
                        TokenType tt = KEYWORDS.get(ident.toUpperCase(Locale.ROOT));
                        if (tt == null) tt = TokenType.IDENT;
                        out.add(new Token(tt, ident, pos));
                        i = j;
                        continue;
                    }
                    throw error(pos, "Unexpected character: " + c);
                }
            }
        }
        out.add(new Token(TokenType.EOF, "", sql.length()));
        return out;
    }

    private static boolean isIdentStart(char c) {
        return Character.isLetter(c) || c == '_';
    }

    private static boolean isIdentPart(char c) {
        return Character.isLetterOrDigit(c) || c == '_';
    }

    private static IllegalArgumentException error(int pos, String msg) {
        return new IllegalArgumentException("Lexer error at pos " + pos + ": " + msg);
    }
}
