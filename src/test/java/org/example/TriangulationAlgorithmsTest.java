package org.example;

import org.example.dataTypes.Model;
import org.example.dataTypes.Polygon;
import org.example.dataTypes.TriangulatedModel;
import org.example.dataTypes.Vector2f;
import org.example.dataTypes.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TriangulationAlgorithmsTest {

    // ---------- Вспомогательные методы ----------

    private static ArrayList<Integer> ints(Integer... values) {
        return new ArrayList<>(List.of(values));
    }

    private static Polygon polygon(Integer... vertexIndices) {
        return new Polygon(ints(vertexIndices));
    }

    private static Polygon polygonWithAttributes(Integer[] vertexIndices,
                                                 Integer[] textureVertexIndices,
                                                 Integer[] normalIndices) {
        return new Polygon(
                vertexIndices == null ? null : ints(vertexIndices),
                textureVertexIndices == null ? null : ints(textureVertexIndices),
                normalIndices == null ? null : ints(normalIndices));
    }

    private static List<List<Integer>> triangleVertexLists(List<Polygon> triangles) {
        return triangles.stream().map(triangle -> (List<Integer>) triangle.vertexIndices).toList();
    }

    private static void assertTriangle(Polygon triangle,
                                       List<Integer> expectedVertexIndices,
                                       List<Integer> expectedTextureIndices,
                                       List<Integer> expectedNormalIndices) {
        assertEquals(expectedVertexIndices, triangle.vertexIndices, "индексы вершин");
        assertEquals(expectedTextureIndices, triangle.textureVertexIndices, "индексы текстурных вершин");
        assertEquals(expectedNormalIndices, triangle.normalIndices, "индексы нормалей");
    }

    private static Model modelWithOnePolygon(Polygon polygon) {
        Model model = new Model();
        model.vertices.addAll(List.of(
                new Vector3f(0, 0, 0),
                new Vector3f(1, 0, 0),
                new Vector3f(1, 1, 0),
                new Vector3f(0, 1, 0)));
        model.polygons.add(polygon);
        return model;
    }

    // ---------- Триангуляция одного полигона ----------

    @Test
    void triangleIsReturnedAsSingleTriangle() {
        List<Polygon> result = TriangulationAlgorithms.SimpleTriangulation(polygon(0, 1, 2));

        assertEquals(1, result.size());
        assertEquals(List.of(List.of(0, 1, 2)), triangleVertexLists(result));
    }

    @Test
    void quadIsSplitIntoTwoTriangles() {
        List<Polygon> result = TriangulationAlgorithms.SimpleTriangulation(polygon(0, 1, 2, 3));

        assertEquals(2, result.size());
        assertEquals(List.of(List.of(0, 1, 2), List.of(0, 2, 3)), triangleVertexLists(result));
    }

    @Test
    void pentagonIsSplitIntoThreeTriangles() {
        List<Polygon> result = TriangulationAlgorithms.SimpleTriangulation(polygon(0, 1, 2, 3, 4));

        assertEquals(3, result.size());
        assertEquals(
                List.of(List.of(0, 1, 2), List.of(0, 2, 3), List.of(0, 3, 4)),
                triangleVertexLists(result));
    }

    @Test
    void arbitraryNgonProducesNMinusTwoTriangles() {
        final int vertexCount = 20;
        Integer[] indices = new Integer[vertexCount];
        for (int i = 0; i < vertexCount; i++) {
            indices[i] = i;
        }

        List<Polygon> result = TriangulationAlgorithms.SimpleTriangulation(polygon(indices));

        assertEquals(vertexCount - 2, result.size());
        for (int i = 0; i < result.size(); i++) {
            Polygon triangle = result.get(i);
            assertEquals(List.of(0, i + 1, i + 2), triangle.vertexIndices);
        }
    }

    @Test
    void nonZeroBasedAndUnsortedIndicesArePreserved() {
        List<Polygon> result = TriangulationAlgorithms.SimpleTriangulation(polygon(4, 1, 9, 2, 7));

        assertEquals(
                List.of(List.of(4, 1, 9), List.of(4, 9, 2), List.of(4, 2, 7)),
                triangleVertexLists(result));
    }

    @Test
    void fanStartsFromFirstVertexOfPolygonNotFromSmallestIndex() {
        List<Polygon> result = TriangulationAlgorithms.SimpleTriangulation(polygon(5, 0, 3, 1));

        // Первая вершина полигона — 5, поэтому все треугольники должны содержать её.
        assertEquals(
                List.of(List.of(5, 0, 3), List.of(5, 3, 1)),
                triangleVertexLists(result));
    }

    @Test
    void duplicateVertexIndicesArePreservedByFan() {
        List<Polygon> result = TriangulationAlgorithms.SimpleTriangulation(polygon(0, 1, 0, 2));

        assertEquals(
                List.of(List.of(0, 1, 0), List.of(0, 0, 2)),
                triangleVertexLists(result));
    }

    @Test
    void textureAndNormalIndicesArePropagated() {
        Polygon source = polygonWithAttributes(
                new Integer[]{2, 5, 1, 4, 7},
                new Integer[]{10, 11, 12, 13, 14},
                new Integer[]{20, 21, 22, 23, 24});

        List<Polygon> result = TriangulationAlgorithms.SimpleTriangulation(source);

        assertEquals(3, result.size());
        assertTriangle(result.get(0), List.of(2, 5, 1), List.of(10, 11, 12), List.of(20, 21, 22));
        assertTriangle(result.get(1), List.of(2, 1, 4), List.of(10, 12, 13), List.of(20, 22, 23));
        assertTriangle(result.get(2), List.of(2, 4, 7), List.of(10, 13, 14), List.of(20, 23, 24));
    }

    @Test
    void quadTextureAndNormalIndicesMatchCorrespondingVertices() {
        Polygon source = polygonWithAttributes(
                new Integer[]{0, 1, 2, 3},
                new Integer[]{4, 5, 6, 7},
                new Integer[]{8, 9, 10, 11});

        List<Polygon> result = TriangulationAlgorithms.SimpleTriangulation(source);

        assertTriangle(result.get(0), List.of(0, 1, 2), List.of(4, 5, 6), List.of(8, 9, 10));
        assertTriangle(result.get(1), List.of(0, 2, 3), List.of(4, 6, 7), List.of(8, 10, 11));
    }

    @Test
    void nullAttributeListsStayNull() {
        Polygon source = polygon(0, 1, 2, 3);

        List<Polygon> result = TriangulationAlgorithms.SimpleTriangulation(source);

        for (Polygon triangle : result) {
            assertNull(triangle.textureVertexIndices);
            assertNull(triangle.normalIndices);
        }
    }

    @Test
    void emptyAttributeListsStayEmpty() {
        Polygon source = polygonWithAttributes(
                new Integer[]{0, 1, 2, 3},
                new Integer[]{},
                new Integer[]{});

        List<Polygon> result = TriangulationAlgorithms.SimpleTriangulation(source);

        for (Polygon triangle : result) {
            assertEquals(List.of(), triangle.textureVertexIndices);
            assertEquals(List.of(), triangle.normalIndices);
        }
    }

    @Test
    void incompleteAttributeListsAreNotBoundToTriangles() {
        // Текстурных индексов 3 на 4 вершины, нормалей 5 на 4 вершины — привязка невозможна.
        Polygon source = polygonWithAttributes(
                new Integer[]{0, 1, 2, 3},
                new Integer[]{0, 1, 2},
                new Integer[]{0, 1, 2, 3, 4});

        List<Polygon> result = TriangulationAlgorithms.SimpleTriangulation(source);

        for (Polygon triangle : result) {
            assertTrue(triangle.textureVertexIndices.isEmpty());
            assertTrue(triangle.normalIndices.isEmpty());
        }
    }

    @Test
    void onlyCompleteAttributeListIsPropagated() {
        Polygon source = polygonWithAttributes(
                new Integer[]{0, 1, 2, 3},
                new Integer[]{5, 6, 7, 8},
                new Integer[]{0, 1, 2});

        List<Polygon> result = TriangulationAlgorithms.SimpleTriangulation(source);

        assertTriangle(result.get(0), List.of(0, 1, 2), List.of(5, 6, 7), List.of());
        assertTriangle(result.get(1), List.of(0, 2, 3), List.of(5, 7, 8), List.of());
    }

    @Test
    void sourcePolygonIsNotModified() {
        ArrayList<Integer> sourceVertices = ints(3, 1, 4, 1, 5);
        ArrayList<Integer> sourceTextures = ints(10, 11, 12, 13, 14);
        ArrayList<Integer> sourceNormals = ints(20, 21, 22, 23, 24);
        Polygon source = new Polygon(sourceVertices, sourceTextures, sourceNormals);

        List<Polygon> result = TriangulationAlgorithms.SimpleTriangulation(source);

        assertEquals(3, result.size());
        assertEquals(List.of(3, 1, 4, 1, 5), source.vertexIndices);
        assertEquals(List.of(10, 11, 12, 13, 14), source.textureVertexIndices);
        assertEquals(List.of(20, 21, 22, 23, 24), source.normalIndices);
        assertEquals(List.of(3, 1, 4, 1, 5), sourceVertices);
    }

    @Test
    void triangleIndexListsAreIndependentFromEachOtherAndFromSource() {
        Polygon source = polygonWithAttributes(
                new Integer[]{0, 1, 2, 3},
                new Integer[]{4, 5, 6, 7},
                new Integer[]{8, 9, 10, 11});

        List<Polygon> result = TriangulationAlgorithms.SimpleTriangulation(source);

        assertNotSame(result.get(0).vertexIndices, result.get(1).vertexIndices);
        assertNotSame(result.get(0).vertexIndices, source.vertexIndices);
        assertNotSame(result.get(0).textureVertexIndices, source.textureVertexIndices);
        assertNotSame(result.get(0).normalIndices, source.normalIndices);

        result.get(0).vertexIndices.add(99);
        result.get(0).textureVertexIndices.add(99);
        result.get(0).normalIndices.add(99);

        assertEquals(List.of(0, 1, 2, 3), source.vertexIndices);
        assertEquals(List.of(4, 5, 6, 7), source.textureVertexIndices);
        assertEquals(List.of(8, 9, 10, 11), source.normalIndices);
        assertEquals(List.of(0, 2, 3), result.get(1).vertexIndices);
    }

    // ---------- Крайние случаи одного полигона ----------

    @Test
    void nullPolygonReturnsEmptyList() {
        assertTrue(TriangulationAlgorithms.SimpleTriangulation(null).isEmpty());
    }

    @Test
    void polygonWithNullVertexIndicesIsReturnedUnchanged() {
        Polygon source = new Polygon(null);

        List<Polygon> result = TriangulationAlgorithms.SimpleTriangulation(source);

        assertEquals(1, result.size());
        assertSame(source, result.get(0));
    }

    @Test
    void polygonWithLessThanThreeVerticesIsReturnedUnchanged() {
        for (int size = 0; size < 3; size++) {
            Integer[] indices = new Integer[size];
            for (int i = 0; i < size; i++) {
                indices[i] = i;
            }
            Polygon source = polygon(indices);

            List<Polygon> result = TriangulationAlgorithms.SimpleTriangulation(source);

            assertEquals(1, result.size(), "полигон из " + size + " вершин");
            assertSame(source, result.get(0), "полигон из " + size + " вершин");
        }
    }

    @Test
    void twoVertexPolygonDoesNotProduceTriangles() {
        List<Polygon> result = TriangulationAlgorithms.SimpleTriangulation(polygon(0, 1));

        assertEquals(1, result.size());
        assertEquals(List.of(0, 1), result.get(0).vertexIndices);
    }

    // ---------- Триангуляция модели ----------

    @Test
    void triangulateCreatesTriangulatedModelAndPreservesVertices() {
        Model source = new Model();
        source.vertices.addAll(List.of(
                new Vector3f(0, 0, 0),
                new Vector3f(1, 0, 0),
                new Vector3f(1, 1, 0),
                new Vector3f(0, 1, 0)));
        source.textureVertices.addAll(List.of(
                new Vector2f(0, 0),
                new Vector2f(1, 0),
                new Vector2f(1, 1),
                new Vector2f(0, 1)));
        source.normals.add(new Vector3f(0, 0, 1));
        source.polygons.add(polygonWithAttributes(
                new Integer[]{0, 1, 2, 3},
                new Integer[]{0, 1, 2, 3},
                new Integer[]{0, 0, 0, 0}));

        TriangulatedModel result = TriangulationAlgorithms.triangulate(source);

        assertInstanceOf(TriangulatedModel.class, result);
        assertInstanceOf(Model.class, result);
        assertEquals(4, result.getVertexCount());
        assertEquals(4, result.textureVertices.size());
        assertEquals(1, result.normals.size());
        assertEquals(2, result.getPolygonCount());
        assertEquals(2, result.getTriangleCount());
        assertEquals(1, result.getSourcePolygonCount());
        assertTrue(result.isTriangulated());

        assertTrue(result.vertices.get(0).equals(new Vector3f(0, 0, 0)));
        assertTrue(result.vertices.get(2).equals(new Vector3f(1, 1, 0)));
        assertTrue(result.textureVertices.get(3).equals(new Vector2f(0, 1)));
        assertTrue(result.normals.get(0).equals(new Vector3f(0, 0, 1)));

        assertTriangle(result.polygons.get(0), List.of(0, 1, 2), List.of(0, 1, 2), List.of(0, 0, 0));
        assertTriangle(result.polygons.get(1), List.of(0, 2, 3), List.of(0, 2, 3), List.of(0, 0, 0));
    }

    @Test
    void triangulateDoesNotMutateSourceModel() {
        Polygon quad = polygon(0, 1, 2, 3);
        Model source = modelWithOnePolygon(quad);

        TriangulatedModel result = TriangulationAlgorithms.triangulate(source);

        assertEquals(1, source.getPolygonCount());
        assertFalse(source.isTriangulated());
        assertEquals(List.of(0, 1, 2, 3), quad.vertexIndices);
        assertEquals(List.of(0, 1, 2, 3), source.polygons.get(0).vertexIndices);
        assertEquals(2, result.getPolygonCount());
        assertNotSame(source.vertices, result.vertices);
        assertNotSame(source.polygons, result.polygons);
        assertNotSame(source, result);
    }

    @Test
    void triangulateMixedPolygonsSumsTrianglesAndKeepsDegeneratePolygons() {
        Model source = new Model();
        source.polygons.add(polygon(0, 1, 2));
        source.polygons.add(polygon(0, 1, 2, 3));
        source.polygons.add(polygon(0, 1, 2, 3, 4));
        Polygon degenerate = polygon(0, 1);
        source.polygons.add(degenerate);

        TriangulatedModel result = TriangulationAlgorithms.triangulate(source);

        // 1 + 2 + 3 + 1 (вырожденный полигон перенесён без изменений) = 7.
        assertEquals(7, result.getPolygonCount());
        assertEquals(6, result.getTriangleCount());
        assertEquals(4, result.getSourcePolygonCount());
        assertFalse(result.isTriangulated());
        assertSame(degenerate, result.polygons.get(6));
        assertEquals(List.of(0, 1), result.polygons.get(6).vertexIndices);
        assertEquals(4, source.getPolygonCount());
    }

    @Test
    void triangulateModelWithDifferentAttributeBindings() {
        Model source = new Model();
        source.polygons.add(polygonWithAttributes(
                new Integer[]{0, 1, 2, 3},
                new Integer[]{0, 1, 2, 3},
                null));
        source.polygons.add(polygon(4, 5, 6));
        source.polygons.add(polygonWithAttributes(
                new Integer[]{4, 5, 6, 7},
                null,
                new Integer[]{0, 1, 2, 3}));

        TriangulatedModel result = TriangulationAlgorithms.triangulate(source);

        assertEquals(2 + 1 + 2, result.getPolygonCount());
        assertEquals(5, result.getTriangleCount());

        Polygon first = result.polygons.get(0);
        assertEquals(List.of(0, 1, 2), first.vertexIndices);
        assertEquals(List.of(0, 1, 2), first.textureVertexIndices);
        assertNull(first.normalIndices);

        Polygon unbound = result.polygons.get(2);
        assertEquals(List.of(4, 5, 6), unbound.vertexIndices);
        assertNull(unbound.textureVertexIndices);
        assertNull(unbound.normalIndices);

        Polygon normalsOnly = result.polygons.get(3);
        assertEquals(List.of(4, 5, 6), normalsOnly.vertexIndices);
        assertNull(normalsOnly.textureVertexIndices);
        assertEquals(List.of(0, 1, 2), normalsOnly.normalIndices);
    }

    @Test
    void triangulateEmptyModelReturnsEmptyTriangulatedModel() {
        Model source = new Model();

        TriangulatedModel result = TriangulationAlgorithms.triangulate(source);

        assertEquals(0, result.getPolygonCount());
        assertEquals(0, result.getTriangleCount());
        assertEquals(0, result.getSourcePolygonCount());
        assertTrue(result.isTriangulated());
        assertTrue(result.vertices.isEmpty());
        assertTrue(result.textureVertices.isEmpty());
        assertTrue(result.normals.isEmpty());
    }

    @Test
    void triangulateHandlesNullCollectionsInSourceModel() {
        Model source = new Model();
        source.vertices = null;
        source.textureVertices = null;
        source.normals = null;
        source.polygons = null;

        TriangulatedModel result = TriangulationAlgorithms.triangulate(source);

        assertTrue(result.vertices.isEmpty());
        assertTrue(result.textureVertices.isEmpty());
        assertTrue(result.normals.isEmpty());
        assertTrue(result.polygons.isEmpty());
        assertEquals(0, result.getSourcePolygonCount());
        assertTrue(result.isTriangulated());
    }

    @Test
    void triangulateNullModelThrowsIllegalArgumentException() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> TriangulationAlgorithms.triangulate(null));

        assertTrue(exception.getMessage().contains("null"));
    }

    @Test
    void triangulateSkipsNullPolygons() {
        Model source = new Model();
        source.polygons.add(null);
        source.polygons.add(polygon(0, 1, 2, 3));
        source.polygons.add(null);

        TriangulatedModel result = TriangulationAlgorithms.triangulate(source);

        assertEquals(2, result.getPolygonCount());
        assertEquals(2, result.getTriangleCount());
        assertTrue(result.isTriangulated());
        assertEquals(3, result.getSourcePolygonCount());
    }

    @Test
    void allTrianglesOfTriangulatedModelHaveThreeValidVertexIndices() {
        Model source = new Model();
        for (int i = 0; i < 10; i++) {
            source.vertices.add(new Vector3f(i, 0, 0));
        }
        // Полигоны используют общий пул вершин и индексы не по порядку.
        source.polygons.add(polygon(9, 2, 5, 0, 7));
        source.polygons.add(polygon(1, 8, 3, 6));
        source.polygons.add(polygon(4, 4, 4));

        TriangulatedModel result = TriangulationAlgorithms.triangulate(source);

        assertEquals(3 + 2 + 1, result.getPolygonCount());
        assertTrue(result.isTriangulated());
        for (Polygon triangle : result.polygons) {
            assertEquals(3, triangle.vertexIndices.size());
            for (Integer vertexIndex : triangle.vertexIndices) {
                assertTrue(vertexIndex >= 0 && vertexIndex < source.vertices.size(),
                        "индекс вершины вне диапазона: " + vertexIndex);
            }
        }
    }

    @Test
    void triangulationPreservesVertexOrderWithinEachTriangle() {
        // Для каждого треугольника порядок обхода должен совпадать с исходным полигоном,
        // иначе после триангуляции изменится ориентация граней.
        Model source = new Model();
        source.polygons.add(polygon(5, 3, 8, 1, 9, 2));
        source.polygons.add(polygon(4, 0, 7, 6));

        TriangulatedModel result = TriangulationAlgorithms.triangulate(source);

        assertEquals(
                List.of(
                        List.of(5, 3, 8), List.of(5, 8, 1), List.of(5, 1, 9), List.of(5, 9, 2),
                        List.of(4, 0, 7), List.of(4, 7, 6)),
                triangleVertexLists(result.polygons));
    }

    @Test
    void triangulateCopiesGeometryButNotPolygonObjectReferences() {
        Polygon sourcePolygon = polygon(0, 1, 2, 3);
        Model source = modelWithOnePolygon(sourcePolygon);

        TriangulatedModel result = TriangulationAlgorithms.triangulate(source);

        assertNotSame(sourcePolygon, result.polygons.get(0));
        assertEquals(List.of(0, 1, 2), result.polygons.get(0).vertexIndices);
        // Ссылки на вершины общие (объекты Vector3f не копируются), но списки — разные.
        assertSame(source.vertices.get(0), result.vertices.get(0));
        assertNotSame(source.vertices, result.vertices);
        assertTrue(result.vertices.get(0).equals(new Vector3f(0, 0, 0)));
    }
}
