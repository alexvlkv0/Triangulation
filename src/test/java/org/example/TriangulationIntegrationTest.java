package org.example;

import org.example.dataTypes.Model;
import org.example.dataTypes.Polygon;
import org.example.dataTypes.TriangulatedModel;
import org.example.dataTypes.Vector2f;
import org.example.dataTypes.Vector3f;
import org.example.objreader.ObjReader;
import org.example.objwriter.ObjWriter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Интеграционные проверки задачи №3: загрузка реальных моделей через ObjReader,
 * триангуляция, выгрузка через ObjWriter и повторное чтение результата.
 * <p>
 * Модели взяты из репозитория курса
 * (https://github.com/hojik1/CGVSU/tree/main/3DModels) и лежат в
 * {@code src/test/resources/models}.
 */
class TriangulationIntegrationTest {

    // ---------- Данные для параметризованных тестов ----------

    /**
     * fileName, vertices, textureVertices, normals, sourcePolygons, trianglesAfterTriangulation
     */
    private static Stream<Arguments> fixtureModels() {
        return Stream.of(
                Arguments.of("caracal_cube.obj", 8, 24, 6, 6, 12),
                Arguments.of("test02.obj", 4, 0, 0, 2, 2),
                Arguments.of("test03.obj", 3, 0, 0, 1, 1),
                Arguments.of("test04.obj", 3, 0, 0, 1, 2),
                Arguments.of("test05.obj", 6, 0, 0, 1, 4),
                Arguments.of("test06.obj", 6, 0, 0, 2, 4),
                Arguments.of("test07.obj", 4, 6, 0, 2, 2),
                Arguments.of("loading_test.obj", 4, 6, 0, 2, 2),
                Arguments.of("torus.obj", 288, 325, 0, 288, 576),
                Arguments.of("teapot_no_uv.obj", 530, 0, 0, 512, 992),
                Arguments.of("triangle.obj", 3, 3, 0, 1, 1)
        );
    }

    // ---------- Вспомогательные методы ----------

    private static String readResource(String fileName) throws IOException {
        try (InputStream stream = TriangulationIntegrationTest.class.getResourceAsStream("/models/" + fileName)) {
            assertNotNull(stream, "Не найден тестовый ресурс /models/" + fileName);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static Model loadModel(String fileName) throws IOException {
        return ObjReader.read(readResource(fileName));
    }

    private static void assertGeometryEquals(Model expected, Model actual) {
        assertEquals(expected.vertices.size(), actual.vertices.size(), "число вершин");
        for (int i = 0; i < expected.vertices.size(); i++) {
            assertTrue(expected.vertices.get(i).equals(actual.vertices.get(i)),
                    "вершина " + i + ": ожидалось " + expected.vertices.get(i) + ", получено " + actual.vertices.get(i));
        }

        assertEquals(expected.textureVertices.size(), actual.textureVertices.size(), "число текстурных вершин");
        for (int i = 0; i < expected.textureVertices.size(); i++) {
            assertTrue(expected.textureVertices.get(i).equals(actual.textureVertices.get(i)),
                    "текстурная вершина " + i);
        }

        assertEquals(expected.normals.size(), actual.normals.size(), "число нормалей");
        for (int i = 0; i < expected.normals.size(); i++) {
            assertTrue(expected.normals.get(i).equals(actual.normals.get(i)),
                    "нормаль " + i);
        }
    }

    private record PolygonSnapshot(List<Integer> vertexIndices,
                                   List<Integer> textureVertexIndices,
                                   List<Integer> normalIndices) {
        static PolygonSnapshot of(Polygon polygon) {
            return new PolygonSnapshot(
                    copyOrNull(polygon.vertexIndices),
                    copyOrNull(polygon.textureVertexIndices),
                    copyOrNull(polygon.normalIndices));
        }

        private static List<Integer> copyOrNull(List<Integer> indices) {
            return indices == null ? null : List.copyOf(indices);
        }
    }

    private static List<PolygonSnapshot> snapshot(Model model) {
        return model.polygons.stream().map(PolygonSnapshot::of).toList();
    }

    private static void assertPolygonsEqual(List<Polygon> expected, List<Polygon> actual) {
        assertEquals(expected.size(), actual.size(), "число полигонов");
        for (int i = 0; i < expected.size(); i++) {
            assertEquals(expected.get(i).vertexIndices, actual.get(i).vertexIndices,
                    "индексы вершин полигона " + i);
            assertEquals(expected.get(i).textureVertexIndices, actual.get(i).textureVertexIndices,
                    "индексы текстурных вершин полигона " + i);
            assertEquals(expected.get(i).normalIndices, actual.get(i).normalIndices,
                    "индексы нормалей полигона " + i);
        }
    }

    /**
     * Независимо от TriangulationAlgorithms проверяет, что результат совпадает
     * с ожидаемым "веером" из первой вершины каждого исходного полигона,
     * включая перенос текстурных и нормальных индексов.
     */
    private static void assertFanTriangulation(Model source, TriangulatedModel result) {
        List<Polygon> actualPolygons = result.polygons;
        int triangleIndex = 0;

        for (int polygonIndex = 0; polygonIndex < source.polygons.size(); polygonIndex++) {
            Polygon polygon = source.polygons.get(polygonIndex);
            List<Integer> vertexIndices = polygon.vertexIndices;
            if (vertexIndices == null || vertexIndices.size() < 3) {
                Polygon actual = actualPolygons.get(triangleIndex++);
                assertEquals(vertexIndices, actual.vertexIndices,
                        "вырожденный полигон " + polygonIndex + " должен быть перенесён без изменений");
                continue;
            }

            for (int position = 2; position < vertexIndices.size(); position++) {
                Polygon actual = actualPolygons.get(triangleIndex++);
                String message = "полигон " + polygonIndex + ", треугольник " + (position - 2);

                assertEquals(
                        List.of(vertexIndices.get(0), vertexIndices.get(position - 1), vertexIndices.get(position)),
                        actual.vertexIndices,
                        message + ": индексы вершин");

                assertMappedIndices(polygon.textureVertexIndices, actual.textureVertexIndices,
                        vertexIndices.size(), position, message + ": текстурные индексы");
                assertMappedIndices(polygon.normalIndices, actual.normalIndices,
                        vertexIndices.size(), position, message + ": индексы нормалей");
            }
        }

        assertEquals(source.polygons.size() == 0 ? 0 : triangleIndex, actualPolygons.size(),
                "количество треугольников в результате");
    }

    private static void assertMappedIndices(List<Integer> sourceIndices,
                                            List<Integer> actualIndices,
                                            int vertexCount,
                                            int position,
                                            String message) {
        if (sourceIndices == null) {
            assertNull(actualIndices, message + ": ожидался null");
        } else if (sourceIndices.size() != vertexCount) {
            assertNotNull(actualIndices, message + ": ожидался пустой список, а не null");
            assertTrue(actualIndices.isEmpty(), message + ": неполная привязка не должна переноситься");
        } else {
            assertEquals(
                    List.of(sourceIndices.get(0), sourceIndices.get(position - 1), sourceIndices.get(position)),
                    actualIndices,
                    message);
        }
    }

    private static void assertTriangulatedResult(Model source, TriangulatedModel result, int expectedTriangles) {
        assertEquals(source.getVertexCount(), result.getVertexCount(), "вершин после триангуляции");
        assertEquals(source.textureVertices.size(), result.textureVertices.size(), "текстурных вершин после триангуляции");
        assertEquals(source.normals.size(), result.normals.size(), "нормалей после триангуляции");
        assertEquals(expectedTriangles, result.getPolygonCount(), "полигонов после триангуляции");
        assertEquals(expectedTriangles, result.getTriangleCount(), "треугольников после триангуляции");
        assertEquals(source.getPolygonCount(), result.getSourcePolygonCount(), "исходных полигонов");
        assertTrue(result.isTriangulated(), "все полигоны результата должны быть треугольниками");
        assertGeometryEquals(source, result);
        assertFanTriangulation(source, result);
    }

    private static double triangleArea(Vector3f a, Vector3f b, Vector3f c) {
        double abx = b.x - a.x;
        double aby = b.y - a.y;
        double abz = b.z - a.z;
        double acx = c.x - a.x;
        double acy = c.y - a.y;
        double acz = c.z - a.z;

        double crossX = aby * acz - abz * acy;
        double crossY = abz * acx - abx * acz;
        double crossZ = abx * acy - aby * acx;
        return 0.5 * Math.sqrt(crossX * crossX + crossY * crossY + crossZ * crossZ);
    }

    // ---------- Чтение и триангуляция ----------

    @ParameterizedTest(name = "{0}")
    @MethodSource("fixtureModels")
    void fixtureModelIsLoadedAndTriangulated(String fileName,
                                             int vertices,
                                             int textureVertices,
                                             int normals,
                                             int sourcePolygons,
                                             int triangles) throws IOException {
        Model source = loadModel(fileName);

        assertEquals(vertices, source.getVertexCount(), "вершин в исходной модели");
        assertEquals(textureVertices, source.textureVertices.size(), "текстурных вершин в исходной модели");
        assertEquals(normals, source.normals.size(), "нормалей в исходной модели");
        assertEquals(sourcePolygons, source.getPolygonCount(), "полигонов в исходной модели");

        List<PolygonSnapshot> sourceBefore = snapshot(source);
        TriangulatedModel result = TriangulationAlgorithms.triangulate(source);

        assertTriangulatedResult(source, result, triangles);
        assertEquals(sourceBefore, snapshot(source), "исходная модель не должна изменяться при триангуляции");
        assertFalse(source instanceof TriangulatedModel, "исходная модель не должна подменяться результатом");
    }

    @Test
    void caracalCubeProducesExpectedTrianglesAndKeepsUvAndNormals() throws IOException {
        TriangulatedModel result = TriangulationAlgorithms.triangulate(loadModel("caracal_cube.obj"));

        assertEquals(12, result.getPolygonCount());
        assertEquals(6, result.getSourcePolygonCount());

        // Каждая грань куба (4 вершины) разбита веером из первой вершины на 2 треугольника.
        List<List<Integer>> expectedVertices = List.of(
                List.of(0, 1, 3), List.of(0, 3, 2),
                List.of(2, 3, 7), List.of(2, 7, 6),
                List.of(6, 7, 5), List.of(6, 5, 4),
                List.of(4, 5, 1), List.of(4, 1, 0),
                List.of(2, 6, 4), List.of(2, 4, 0),
                List.of(7, 3, 1), List.of(7, 1, 5));
        List<List<Integer>> expectedTextures = List.of(
                List.of(0, 1, 2), List.of(0, 2, 3),
                List.of(4, 5, 6), List.of(4, 6, 7),
                List.of(8, 9, 10), List.of(8, 10, 11),
                List.of(12, 13, 14), List.of(12, 14, 15),
                List.of(16, 17, 18), List.of(16, 18, 19),
                List.of(20, 21, 22), List.of(20, 22, 23));
        List<List<Integer>> expectedNormals = List.of(
                List.of(0, 0, 0), List.of(0, 0, 0),
                List.of(1, 1, 1), List.of(1, 1, 1),
                List.of(2, 2, 2), List.of(2, 2, 2),
                List.of(3, 3, 3), List.of(3, 3, 3),
                List.of(4, 4, 4), List.of(4, 4, 4),
                List.of(5, 5, 5), List.of(5, 5, 5));

        for (int i = 0; i < expectedVertices.size(); i++) {
            Polygon triangle = result.polygons.get(i);
            assertEquals(expectedVertices.get(i), triangle.vertexIndices, "вершины треугольника " + i);
            assertEquals(expectedTextures.get(i), triangle.textureVertexIndices, "UV треугольника " + i);
            assertEquals(expectedNormals.get(i), triangle.normalIndices, "нормали треугольника " + i);
        }
    }

    @Test
    void smallPolygonsProduceExpectedFanTriangles() throws IOException {
        assertEquals(
                List.of(List.of(0, 1, 2), List.of(0, 2, 3), List.of(0, 3, 4), List.of(0, 4, 5)),
                trianglesOf("test05.obj"));
        assertEquals(
                List.of(List.of(0, 1, 4), List.of(0, 4, 5), List.of(1, 2, 3), List.of(1, 3, 4)),
                trianglesOf("test06.obj"));
        assertEquals(
                List.of(List.of(0, 1, 3), List.of(1, 2, 3)),
                trianglesOf("test07.obj"));
        assertEquals(
                List.of(List.of(0, 1, 3), List.of(1, 2, 3)),
                trianglesOf("loading_test.obj"));
        assertEquals(
                List.of(List.of(0, 1, 0), List.of(0, 0, 2)),
                trianglesOf("test04.obj"));
        assertEquals(List.of(List.of(2, 0, 1)), trianglesOf("triangle.obj"));
        assertEquals(List.of(List.of(0, 1, 2)), trianglesOf("test03.obj"));
        assertEquals(List.of(List.of(0, 1, 2), List.of(1, 3, 2)), trianglesOf("test02.obj"));
    }

    private static List<List<Integer>> trianglesOf(String fileName) throws IOException {
        return TriangulationAlgorithms.triangulate(loadModel(fileName)).polygons.stream()
                .map(polygon -> (List<Integer>) polygon.vertexIndices)
                .toList();
    }

    @Test
    void texturedTestModelKeepsExactTextureIndices() throws IOException {
        TriangulatedModel result = TriangulationAlgorithms.triangulate(loadModel("test07.obj"));

        assertEquals(2, result.getPolygonCount());
        assertEquals(List.of(0, 1, 3), result.polygons.get(0).vertexIndices);
        assertEquals(List.of(0, 1, 2), result.polygons.get(0).textureVertexIndices);
        assertEquals(List.of(1, 2, 3), result.polygons.get(1).vertexIndices);
        assertEquals(List.of(3, 4, 5), result.polygons.get(1).textureVertexIndices);
        // ObjReader для отсутствующих нормалей создаёт пустой список, а не null.
        assertTrue(result.polygons.get(0).normalIndices.isEmpty());
        assertTrue(result.polygons.get(1).normalIndices.isEmpty());
    }

    @Test
    void caracalCubeSurfaceAreaIsPreservedByTriangulation() throws IOException {
        Model source = loadModel("caracal_cube.obj");
        TriangulatedModel result = TriangulationAlgorithms.triangulate(source);

        double area = 0;
        for (Polygon triangle : result.polygons) {
            List<Integer> indices = triangle.vertexIndices;
            Vector3f a = source.vertices.get(indices.get(0));
            Vector3f b = source.vertices.get(indices.get(1));
            Vector3f c = source.vertices.get(indices.get(2));
            double triangleArea = triangleArea(a, b, c);
            assertTrue(triangleArea > 0, "треугольник должен быть невырожденным");
            area += triangleArea;
        }

        // Куб со стороной 2: 6 граней по 4 -> площадь поверхности 24.
        assertEquals(24.0, area, 1e-4);
    }

    // ---------- Запись и roundtrip ----------

    @ParameterizedTest(name = "{0}")
    @MethodSource("fixtureModels")
    void triangulatedFixtureSurvivesObjWriterAndObjReaderRoundTrip(String fileName,
                                                                   int vertices,
                                                                   int textureVertices,
                                                                   int normals,
                                                                   int sourcePolygons,
                                                                   int triangles) throws IOException {
        Model source = loadModel(fileName);
        TriangulatedModel triangulated = TriangulationAlgorithms.triangulate(source);

        String objText = ObjWriter.write(triangulated);
        Model reread = ObjReader.read(objText);
        TriangulatedModel rereadTriangulated = TriangulationAlgorithms.triangulate(reread);

        assertEquals(vertices, reread.getVertexCount(), "вершин после roundtrip");
        assertEquals(textureVertices, reread.textureVertices.size(), "текстурных вершин после roundtrip");
        assertEquals(normals, reread.normals.size(), "нормалей после roundtrip");
        assertEquals(triangles, reread.getPolygonCount(), "полигонов после roundtrip");
        assertTrue(reread.isTriangulated(), "после roundtrip все полигоны должны быть треугольниками");

        assertGeometryEquals(triangulated, reread);
        assertPolygonsEqual(triangulated.polygons, reread.polygons);
        // reread — уже триангулированная модель, поэтому источником для проверки
        // "веера" выступает именно она (у неё triangles полигонов).
        assertTriangulatedResult(reread, rereadTriangulated, triangles);
    }

    @Test
    void objWriterWritesToFileAndReaderReadsItBack(@TempDir Path tempDir) throws IOException {
        Model source = loadModel("caracal_cube.obj");
        TriangulatedModel triangulated = TriangulationAlgorithms.triangulate(source);

        Path output = tempDir.resolve("caracal_cube_triangulated.obj");
        ObjWriter.write(triangulated, output);

        assertTrue(Files.exists(output), "файл результата должен быть создан");
        String fileContent = Files.readString(output, StandardCharsets.UTF_8);
        assertEquals(ObjWriter.write(triangulated), fileContent);

        Model reread = ObjReader.read(fileContent);
        assertEquals(8, reread.getVertexCount());
        assertEquals(24, reread.textureVertices.size());
        assertEquals(6, reread.normals.size());
        assertEquals(12, reread.getPolygonCount());
        assertTrue(reread.isTriangulated());
        assertGeometryEquals(triangulated, reread);
        assertPolygonsEqual(triangulated.polygons, reread.polygons);
    }

    @Test
    void mixedTextureAndNormalBindingsSurviveTriangulationAndRoundTrip() {
        String obj = """
                v 0 0 0
                v 1 0 0
                v 1 1 0
                v 0 1 0
                vt 0 0
                vt 1 0
                vt 1 1
                vt 0 1
                vn 0 0 1
                f 1/1/1 2/2/1 3/3/1
                f 1/1 2/2 3/3 4/4
                f 1//1 2//1 3//1
                f 1 2 3 4
                """;

        Model source = ObjReader.read(obj);
        assertEquals(4, source.getPolygonCount());
        assertFalse(source.isTriangulated());

        TriangulatedModel triangulated = TriangulationAlgorithms.triangulate(source);
        assertEquals(6, triangulated.getPolygonCount());
        assertEquals(4, triangulated.getSourcePolygonCount());
        assertTrue(triangulated.isTriangulated());

        // Треугольник с UV и нормалями.
        assertEquals(List.of(0, 1, 2), triangulated.polygons.get(0).textureVertexIndices);
        assertEquals(List.of(0, 0, 0), triangulated.polygons.get(0).normalIndices);
        // Квад с UV без нормалей.
        assertEquals(List.of(0, 1, 2), triangulated.polygons.get(1).textureVertexIndices);
        assertTrue(triangulated.polygons.get(1).normalIndices.isEmpty());
        assertEquals(List.of(0, 2, 3), triangulated.polygons.get(2).textureVertexIndices);
        assertTrue(triangulated.polygons.get(2).normalIndices.isEmpty());
        // Треугольник с нормалями без UV.
        assertTrue(triangulated.polygons.get(3).textureVertexIndices.isEmpty());
        assertEquals(List.of(0, 0, 0), triangulated.polygons.get(3).normalIndices);
        // Квад без UV и нормалей.
        assertTrue(triangulated.polygons.get(4).textureVertexIndices.isEmpty());
        assertTrue(triangulated.polygons.get(4).normalIndices.isEmpty());
        assertTrue(triangulated.polygons.get(5).textureVertexIndices.isEmpty());
        assertTrue(triangulated.polygons.get(5).normalIndices.isEmpty());

        String written = ObjWriter.write(triangulated);
        Model reread = ObjReader.read(written);

        assertEquals(6, reread.getPolygonCount());
        assertTrue(reread.isTriangulated());
        assertGeometryEquals(triangulated, reread);
        assertPolygonsEqual(triangulated.polygons, reread.polygons);
        assertTrue(written.contains("f 1/1/1 2/2/1 3/3/1"), "должна сохраниться грань v/vt/vn");
        assertTrue(written.contains("f 1/1 3/3 4/4"), "должна сохраниться грань v/vt");
        assertTrue(written.contains("f 1//1 2//1 3//1"), "должна сохраниться грань v//vn");
        assertTrue(written.contains("f 1 2 3"), "должна сохраниться грань v");
    }

    @Test
    void emptyModelSurvivesTriangulationAndRoundTrip() {
        Model source = ObjReader.read("");

        assertEquals(0, source.getVertexCount());
        assertEquals(0, source.getPolygonCount());
        assertTrue(source.isTriangulated());

        TriangulatedModel triangulated = TriangulationAlgorithms.triangulate(source);
        assertEquals(0, triangulated.getPolygonCount());
        assertEquals(0, triangulated.getSourcePolygonCount());
        assertTrue(triangulated.isTriangulated());

        String written = ObjWriter.write(triangulated);
        assertEquals("", written);

        Model reread = ObjReader.read(written);
        assertEquals(0, reread.getVertexCount());
        assertEquals(0, reread.getPolygonCount());
        assertTrue(reread.isTriangulated());
    }

    @Test
    void triangulationDoesNotRequireNormalsOrTextureVertices() throws IOException {
        Model source = loadModel("teapot_no_uv.obj");
        assertEquals(0, source.textureVertices.size());
        assertEquals(0, source.normals.size());

        TriangulatedModel result = TriangulationAlgorithms.triangulate(source);

        assertEquals(992, result.getPolygonCount());
        assertTrue(result.isTriangulated());
        for (Polygon triangle : result.polygons) {
            assertTrue(triangle.textureVertexIndices.isEmpty());
            assertTrue(triangle.normalIndices.isEmpty());
        }
    }

    @Test
    void torusTextureIndicesArePreservedForEveryTriangle() throws IOException {
        Model source = loadModel("torus.obj");
        TriangulatedModel result = TriangulationAlgorithms.triangulate(source);

        assertEquals(576, result.getPolygonCount());
        assertEquals(325, result.textureVertices.size());
        assertTrue(result.isTriangulated());
        for (Polygon triangle : result.polygons) {
            assertEquals(3, triangle.vertexIndices.size());
            assertEquals(3, triangle.textureVertexIndices.size());
            assertTrue(triangle.normalIndices.isEmpty());
            for (Integer textureIndex : triangle.textureVertexIndices) {
                assertTrue(textureIndex >= 0 && textureIndex < source.textureVertices.size(),
                        "индекс текстурной вершины вне диапазона: " + textureIndex);
            }
        }
        assertFanTriangulation(source, result);
    }

    @Test
    void allFixtureFilesArePresentAndNotEmpty() throws IOException {
        for (Arguments arguments : fixtureModels().toList()) {
            String fileName = (String) arguments.get()[0];
            String content = readResource(fileName);
            assertFalse(content.isBlank(), "файл " + fileName + " не должен быть пустым");
        }
    }
}
