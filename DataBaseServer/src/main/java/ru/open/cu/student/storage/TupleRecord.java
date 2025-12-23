package ru.open.cu.student.storage;

/** Raw record bytes together with its TID. */
public record TupleRecord(TID tid, byte[] bytes) {
}
