package org.example.dataTypes;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VectorTest {

    @Test
    void vector2fStoresCoordinates() {
        Vector2f vector = new Vector2f(1.5f, -2.25f);

        assertEquals(1.5f, vector.x);
        assertEquals(-2.25f, vector.y);
    }

    @Test
    void vector3fStoresCoordinates() {
        Vector3f vector = new Vector3f(1.5f, -2.25f, 3.75f);

        assertEquals(1.5f, vector.x);
        assertEquals(-2.25f, vector.y);
        assertEquals(3.75f, vector.z);
    }

    @Test
    void vector2fEqualsUsesTolerance() {
        Vector2f vector = new Vector2f(0, 0);

        assertTrue(vector.equals(new Vector2f(1e-8f, -1e-8f)));
        assertFalse(vector.equals(new Vector2f(1e-6f, 0)));
        assertFalse(vector.equals((Vector2f) null));
    }

    @Test
    void vector3fEqualsUsesTolerance() {
        Vector3f vector = new Vector3f(0, 0, 0);

        assertTrue(vector.equals(new Vector3f(1e-8f, -1e-8f, 1e-8f)));
        assertFalse(vector.equals(new Vector3f(0, 1e-6f, 0)));
        assertFalse(vector.equals((Vector3f) null));
    }

    @Test
    void vectorToStringContainsCoordinates() {
        assertTrue(new Vector2f(1, 2).toString().contains("1.0"));
        assertTrue(new Vector3f(1, 2, 3).toString().contains("3.0"));
    }
}
