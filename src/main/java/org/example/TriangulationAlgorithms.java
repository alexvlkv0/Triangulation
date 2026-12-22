package org.example;


import org.example.dataTypes.Polygon;

import java.util.ArrayList;
import java.util.List;

public class TriangulationAlgorithms {

    public static List<Polygon> SimpleTriangulation(Polygon nVertexPolygon) {
        final ArrayList<Integer> vIndices = nVertexPolygon.vertexIndices;
        if (vIndices == null || vIndices.size() < 3) return List.of(nVertexPolygon);

        ArrayList<Polygon> trianglePolygons = new ArrayList<>();
        final Integer firstVertexIndex = vIndices.getFirst();
        //TODO: привязать текстурные вершины и нормали
        for (int vertexIndex = vIndices.get(2); vertexIndex < vIndices.size(); vertexIndex++) {
            ArrayList<Integer> triangleVertexIndices = new ArrayList<>();
            triangleVertexIndices.add(firstVertexIndex);
            triangleVertexIndices.add(vertexIndex-1);
            triangleVertexIndices.add(vertexIndex);

            trianglePolygons.add(new Polygon(triangleVertexIndices));
        }

        return trianglePolygons;
    }


}
