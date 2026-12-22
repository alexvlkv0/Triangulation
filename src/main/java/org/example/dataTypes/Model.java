package org.example.dataTypes;

import java.util.ArrayList;

/**
 * Базовая полигональная модель: вершины, текстурные вершины, нормали и полигоны.
 * <p>
 * Поля и методы, общие для исходной и обработанной модели, вынесены сюда.
 * Модель, прошедшая триангуляцию, хранится в наследнике {@link TriangulatedModel}.
 */
public class Model {
    public ArrayList<Vector3f> vertices = new ArrayList<>();
    public ArrayList<Vector2f> textureVertices = new ArrayList<>();
    public ArrayList<Vector3f> normals = new ArrayList<>();
    public ArrayList<Polygon> polygons = new ArrayList<>();

    public int getVertexCount() {
        return vertices.size();
    }

    public int getPolygonCount() {
        return polygons.size();
    }

    /**
     * Проверяет, что каждый полигон модели является треугольником.
     * Пустая модель считается триангулированной.
     */
    public boolean isTriangulated() {
        for (Polygon polygon : polygons) {
            if (polygon == null || polygon.vertexIndices == null || polygon.vertexIndices.size() != 3) {
                return false;
            }
        }
        return true;
    }
}
