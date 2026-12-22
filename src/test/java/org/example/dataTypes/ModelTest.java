package org.example.dataTypes;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModelTest {

    private static Polygon polygon(Integer... indices) {
        return new Polygon(new ArrayList<>(List.of(indices)));
    }

    private static TriangulatedModel emptyTriangulatedModel(Model source) {
        return new TriangulatedModel(source, List.of());
    }

    @Test
    void newModelHasEmptyCollectionsAndIsTriangulated() {
        Model model = new Model();

        assertTrue(model.vertices.isEmpty());
        assertTrue(model.textureVertices.isEmpty());
        assertTrue(model.normals.isEmpty());
        assertTrue(model.polygons.isEmpty());
        assertEquals(0, model.getVertexCount());
        assertEquals(0, model.getPolygonCount());
        assertTrue(model.isTriangulated());
    }

    @Test
    void countsReflectCollectionSizes() {
        Model model = new Model();
        model.vertices.addAll(List.of(
                new Vector3f(0, 0, 0),
                new Vector3f(1, 0, 0),
                new Vector3f(0, 1, 0)));
        model.polygons.add(polygon(0, 1, 2));
        model.polygons.add(polygon(0, 1, 2));

        assertEquals(3, model.getVertexCount());
        assertEquals(2, model.getPolygonCount());
        assertTrue(model.isTriangulated());
    }

    @Test
    void isTriangulatedIsTrueOnlyWhenAllPolygonsAreTriangles() {
        Model model = new Model();
        model.polygons.add(polygon(0, 1, 2));
        assertTrue(model.isTriangulated());

        model.polygons.add(polygon(0, 1, 2, 3));
        assertFalse(model.isTriangulated());
    }

    @Test
    void isTriangulatedIsFalseForNullPolygon() {
        Model model = new Model();
        model.polygons.add(polygon(0, 1, 2));
        model.polygons.add(null);

        assertFalse(model.isTriangulated());
    }

    @Test
    void isTriangulatedIsFalseForPolygonWithNullVertexIndices() {
        Model model = new Model();
        model.polygons.add(polygon(0, 1, 2));
        model.polygons.add(new Polygon(null));

        assertFalse(model.isTriangulated());
    }

    @Test
    void isTriangulatedIsFalseForEmptyVertexIndexList() {
        Model model = new Model();
        model.polygons.add(new Polygon(new ArrayList<>()));

        assertFalse(model.isTriangulated());
    }

    @Test
    void triangulatedModelIsAModelAndInheritsCommonFields() {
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
        source.polygons.add(polygon(0, 1, 2, 3));

        TriangulatedModel result = new TriangulatedModel(source, List.of(
                polygon(0, 1, 2),
                polygon(0, 2, 3)));

        assertInstanceOf(Model.class, result);
        assertEquals(4, result.getVertexCount());
        assertEquals(2, result.getPolygonCount());
        assertTrue(result.isTriangulated());
        assertEquals(1, result.getSourcePolygonCount());
        assertEquals(2, result.getTriangleCount());
        assertSame(source.vertices.get(0), result.vertices.get(0));
        assertTrue(result.textureVertices.get(1).equals(new Vector2f(1, 0)));
        assertTrue(result.normals.get(0).equals(new Vector3f(0, 0, 1)));
    }

    @Test
    void triangulatedModelStoresSourcePolygonCountEvenWhenResultIsEmpty() {
        Model source = new Model();
        source.polygons.add(polygon(0, 1, 2));
        source.polygons.add(polygon(0, 1, 2, 3));
        source.polygons.add(polygon(0, 1, 2, 3, 4));

        TriangulatedModel result = emptyTriangulatedModel(source);

        assertEquals(3, result.getSourcePolygonCount());
        assertEquals(0, result.getPolygonCount());
        assertEquals(0, result.getTriangleCount());
        assertTrue(result.isTriangulated());
    }

    @Test
    void triangulatedModelCopiesCollectionsFromSourceAndPassedList() {
        Model source = new Model();
        source.vertices.add(new Vector3f(1, 2, 3));
        source.textureVertices.add(new Vector2f(4, 5));
        source.normals.add(new Vector3f(6, 7, 8));
        source.polygons.add(polygon(0, 1, 2));

        List<Polygon> passedPolygons = new ArrayList<>();
        passedPolygons.add(polygon(0, 1, 2));

        TriangulatedModel result = new TriangulatedModel(source, passedPolygons);

        assertNotSame(source.vertices, result.vertices);
        assertNotSame(source.textureVertices, result.textureVertices);
        assertNotSame(source.normals, result.normals);
        assertNotSame(source.polygons, result.polygons);
        assertNotSame(passedPolygons, result.polygons);

        source.vertices.add(new Vector3f(9, 9, 9));
        source.textureVertices.add(new Vector2f(9, 9));
        source.normals.add(new Vector3f(9, 9, 9));
        source.polygons.add(polygon(0, 1, 2, 3));
        passedPolygons.add(polygon(0, 1, 2));

        assertEquals(1, result.vertices.size());
        assertEquals(1, result.textureVertices.size());
        assertEquals(1, result.normals.size());
        assertEquals(1, result.polygons.size());
        // Количество исходных полигонов зафиксировано в момент создания результата.
        assertEquals(1, result.getSourcePolygonCount());
    }

    @Test
    void triangulatedModelHandlesNullSourceCollections() {
        Model source = new Model();
        source.vertices = null;
        source.textureVertices = null;
        source.normals = null;
        source.polygons = null;

        TriangulatedModel result = emptyTriangulatedModel(source);

        assertTrue(result.vertices.isEmpty());
        assertTrue(result.textureVertices.isEmpty());
        assertTrue(result.normals.isEmpty());
        assertTrue(result.polygons.isEmpty());
        assertEquals(0, result.getSourcePolygonCount());
        assertEquals(0, result.getTriangleCount());
        assertTrue(result.isTriangulated());
    }

    @Test
    void getTriangleCountIgnoresNonTrianglesAndNulls() {
        Model source = new Model();
        TriangulatedModel result = new TriangulatedModel(source, List.of(
                polygon(0, 1, 2),
                polygon(0, 1, 2, 3),
                polygon(0, 1),
                polygon(0, 1, 2, 3, 4)));

        assertEquals(4, result.getPolygonCount());
        assertEquals(1, result.getTriangleCount());
        assertFalse(result.isTriangulated());
    }

    @Test
    void triangulatedModelRejectsNullSource() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new TriangulatedModel(null, List.of()));

        assertTrue(exception.getMessage().contains("null"));
    }

    @Test
    void triangulatedModelRejectsNullPolygonList() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new TriangulatedModel(new Model(), null));

        assertTrue(exception.getMessage().contains("null"));
    }
}
