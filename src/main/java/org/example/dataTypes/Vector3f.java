package org.example.dataTypes;

/**
 * Трёхмерный вектор для хранения вершин и нормалей.
 * <p>
 * Это заготовка для собственной библиотеки линейной алгебры (задача 7).
 */
public class Vector3f {
    public float x;
    public float y;
    public float z;

    public Vector3f(float x, float y, float z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public boolean equals(Vector3f other) {
        if (other == null) {
            return false;
        }
        final float eps = 1e-7f;
        return Math.abs(x - other.x) < eps
                && Math.abs(y - other.y) < eps
                && Math.abs(z - other.z) < eps;
    }

    @Override
    public String toString() {
        return "Vector3f(" + x + ", " + y + ", " + z + ")";
    }
}
