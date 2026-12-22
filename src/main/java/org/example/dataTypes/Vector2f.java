package org.example.dataTypes;

/**
 * Двумерный вектор для хранения текстурных координат.
 * <p>
 * Это заготовка для собственной библиотеки линейной алгебры (задача 7).
 */
public class Vector2f {
    public float x;
    public float y;

    public Vector2f(float x, float y) {
        this.x = x;
        this.y = y;
    }

    public boolean equals(Vector2f other) {
        if (other == null) {
            return false;
        }
        final float eps = 1e-7f;
        return Math.abs(x - other.x) < eps && Math.abs(y - other.y) < eps;
    }

    @Override
    public String toString() {
        return "Vector2f(" + x + ", " + y + ")";
    }
}
