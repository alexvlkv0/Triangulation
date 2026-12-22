package org.example.dataTypes;

import java.util.ArrayList;
import java.util.List;

public class TriangulatedModel extends Model {
    private final int sourcePolygonCount;

    /**
     * @param source               исходная модель, из которой скопированы вершины,
     *                             текстурные вершины и нормали
     * @param triangulatedPolygons полигоны, полученные после триангуляции
     */
    public TriangulatedModel(Model source, List<Polygon> triangulatedPolygons) {
        if (source == null) {
            throw new IllegalArgumentException("Исходная модель не может быть null");
        }
        if (triangulatedPolygons == null) {
            throw new IllegalArgumentException("Список триангулированных полигонов не может быть null");
        }

        this.vertices = source.vertices == null ? new ArrayList<>() : new ArrayList<>(source.vertices);
        this.textureVertices = source.textureVertices == null ? new ArrayList<>() : new ArrayList<>(source.textureVertices);
        this.normals = source.normals == null ? new ArrayList<>() : new ArrayList<>(source.normals);
        this.polygons = new ArrayList<>(triangulatedPolygons);
        this.sourcePolygonCount = source.polygons == null ? 0 : source.polygons.size();
    }

    /** Количество полигонов в исходной модели до триангуляции. */
    public int getSourcePolygonCount() {
        return sourcePolygonCount;
    }

    public int getTriangleCount() {
        int count = 0;
        for (Polygon polygon : polygons) {
            if (polygon != null && polygon.vertexIndices != null && polygon.vertexIndices.size() == 3) {
                count++;
            }
        }
        return count;
    }
}
