package org.example;

import org.example.dataTypes.Model;
import org.example.dataTypes.Polygon;
import org.example.dataTypes.TriangulatedModel;

import java.util.ArrayList;
import java.util.List;

public class TriangulationAlgorithms {

    public static List<Polygon> SimpleTriangulation(Polygon nVertexPolygon) {
        if (nVertexPolygon == null) {
            return List.of();
        }
        final ArrayList<Integer> vIndices = nVertexPolygon.vertexIndices;
        if (vIndices == null || vIndices.size() < 3) return List.of(nVertexPolygon);

        ArrayList<Polygon> trianglePolygons = new ArrayList<>();
        final Integer firstVertexIndex = vIndices.getFirst();

        for (int vertexPosition = 2; vertexPosition < vIndices.size(); vertexPosition++) {
            ArrayList<Integer> triangleVertexIndices = new ArrayList<>();
            triangleVertexIndices.add(firstVertexIndex);
            triangleVertexIndices.add(vIndices.get(vertexPosition - 1));
            triangleVertexIndices.add(vIndices.get(vertexPosition));

            ArrayList<Integer> triangleTextureVertexIndices = triangleIndices(
                    nVertexPolygon.textureVertexIndices, vIndices.size(), vertexPosition);
            ArrayList<Integer> triangleNormalIndices = triangleIndices(
                    nVertexPolygon.normalIndices, vIndices.size(), vertexPosition);

            trianglePolygons.add(new Polygon(triangleVertexIndices, triangleTextureVertexIndices, triangleNormalIndices));
        }

        return trianglePolygons;
    }

    public static TriangulatedModel triangulate(Model model) {
        if (model == null) {
            throw new IllegalArgumentException("Модель не может быть null");
        }

        ArrayList<Polygon> trianglePolygons = new ArrayList<>();
        if (model.polygons != null) {
            for (Polygon polygon : model.polygons) {
                trianglePolygons.addAll(SimpleTriangulation(polygon));
            }
        }

        return new TriangulatedModel(model, trianglePolygons);
    }

    private static ArrayList<Integer> triangleIndices(ArrayList<Integer> sourceIndices,
                                                      int vertexCount,
                                                      int vertexPosition) {
        if (sourceIndices == null) {
            return null;
        }
        if (sourceIndices.size() != vertexCount) {
            return new ArrayList<>();
        }

        ArrayList<Integer> result = new ArrayList<>();
        result.add(sourceIndices.getFirst());
        result.add(sourceIndices.get(vertexPosition - 1));
        result.add(sourceIndices.get(vertexPosition));
        return result;
    }
}
