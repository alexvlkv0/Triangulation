package org.example.objreader;

/**
 * Исключение, возникающее при разборе содержимого OBJ-файла.
 * <p>
 * Адаптировано из учебного проекта hojik1/CGVSU (Task3/ObjReaderInitial).
 */
public class ObjReaderException extends RuntimeException {
    public ObjReaderException(String errorMessage, int lineInd) {
        super("Error parsing OBJ file on line: " + lineInd + ". " + errorMessage);
    }
}
