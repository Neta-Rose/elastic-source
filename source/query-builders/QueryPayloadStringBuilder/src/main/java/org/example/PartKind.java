package org.example;

public enum PartKind {
    ORIGINAL,
    CATENATE,
    OK,
    NOT_OK,
    DELIMITER,
    WORD,
    NUMBER;

    public static boolean isNonAlnum(PartKind kind) {
        return kind == OK;
    }

    public static boolean isPayloadNeededType(String type) {
        try {
            return isNonAlnum(PartKind.valueOf(type));
        } catch (Exception exception) {
            return false;
        }
    }
}
