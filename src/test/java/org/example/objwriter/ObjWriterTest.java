package org.example.objwriter;

import org.example.TriangulationAlgorithms;
import org.example.dataTypes.Model;
import org.example.dataTypes.Polygon;
import org.example.dataTypes.TriangulatedModel;
import org.example.dataTypes.Vector2f;
import org.example.dataTypes.Vector3f;
import org.example.objreader.ObjReader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Тесты {@link ObjWriter}: точный формат вывода, все варианты граней,
 * запись в файл, валидация и roundtrip всех фикстур курса через
 * {@link ObjReader}.
 */
class ObjWriterTest {

    // ---------- Вспомогательные методы ----------

    private static Stream<String> fixtureNames() {
        return Stream.of(
                "caracal_cube.obj",
                "test02.obj",
                "test03.obj",
                "test04.obj",
                "test05.obj",
                "test06.obj",
                "test07.obj",
                "loading_test.obj",
                "torus.obj",
                "teapot_no_uv.obj",
                "triangle.obj"
        );
    }

    private static String readResource(String fileName) {
        InputStream stream = ObjWriterTest.class.getResourceAsStream("/models/" + fileName);
        assertNotNull(stream, "Не найден тестовый ресурс /models/" + fileName);
        try (InputStream in = stream) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Не удалось прочитать /models/" + fileName, e);
        }
    }

    private static Model loadFixture(String fileName) {
        return ObjReader.read(readResource(fileName));
    }

    /** Список индексов; в отличие от {@link List#of}, допускает null-элементы. */
    private static ArrayList<Integer> ints(Integer... values) {
        return new ArrayList<>(Arrays.asList(values));
    }

    private static Model triangleModel() {
        Model model = new Model();
        model.vertices.addAll(List.of(
                new Vector3f(0.0f, 0.0f, 0.0f),
                new Vector3f(1.0f, 0.0f, 0.0f),
                new Vector3f(0.0f, 1.0f, 0.0f)));
        return model;
    }

    private static void assertModelsEqual(Model expected, Model actual) {
        assertNotNull(actual);

        assertEquals(expected.vertices.size(), actual.vertices.size(), "число вершин");
        for (int i = 0; i < expected.vertices.size(); i++) {
            Vector3f e = expected.vertices.get(i);
            Vector3f a = actual.vertices.get(i);
            assertNotNull(a, "вершина " + i);
            assertEquals(Float.floatToIntBits(e.x), Float.floatToIntBits(a.x), "вершина " + i + ".x");
            assertEquals(Float.floatToIntBits(e.y), Float.floatToIntBits(a.y), "вершина " + i + ".y");
            assertEquals(Float.floatToIntBits(e.z), Float.floatToIntBits(a.z), "вершина " + i + ".z");
        }

        assertEquals(expected.textureVertices.size(), actual.textureVertices.size(), "число текстурных вершин");
        for (int i = 0; i < expected.textureVertices.size(); i++) {
            Vector2f e = expected.textureVertices.get(i);
            Vector2f a = actual.textureVertices.get(i);
            assertNotNull(a, "текстурная вершина " + i);
            assertEquals(Float.floatToIntBits(e.x), Float.floatToIntBits(a.x), "текстурная вершина " + i + ".x");
            assertEquals(Float.floatToIntBits(e.y), Float.floatToIntBits(a.y), "текстурная вершина " + i + ".y");
        }

        assertEquals(expected.normals.size(), actual.normals.size(), "число нормалей");
        for (int i = 0; i < expected.normals.size(); i++) {
            Vector3f e = expected.normals.get(i);
            Vector3f a = actual.normals.get(i);
            assertNotNull(a, "нормаль " + i);
            assertEquals(Float.floatToIntBits(e.x), Float.floatToIntBits(a.x), "нормаль " + i + ".x");
            assertEquals(Float.floatToIntBits(e.y), Float.floatToIntBits(a.y), "нормаль " + i + ".y");
            assertEquals(Float.floatToIntBits(e.z), Float.floatToIntBits(a.z), "нормаль " + i + ".z");
        }

        assertEquals(expected.polygons.size(), actual.polygons.size(), "число полигонов");
        for (int i = 0; i < expected.polygons.size(); i++) {
            Polygon e = expected.polygons.get(i);
            Polygon a = actual.polygons.get(i);
            assertNotNull(a, "полигон " + i);
            assertEquals(e.vertexIndices, a.vertexIndices, "полигон " + i + ": индексы вершин");
            assertEquals(e.textureVertexIndices, a.textureVertexIndices, "полигон " + i + ": текстурные индексы");
            assertEquals(e.normalIndices, a.normalIndices, "полигон " + i + ": нормальные индексы");
        }
    }

    // ---------- Точный формат вывода ----------

    @Test
    void writesEmptyModelAsEmptyString() {
        assertEquals("", ObjWriter.write(new Model()));

        Model withNullCollections = new Model();
        withNullCollections.vertices = null;
        withNullCollections.textureVertices = null;
        withNullCollections.normals = null;
        withNullCollections.polygons = null;
        assertEquals("", ObjWriter.write(withNullCollections));
    }

    @Test
    void writesVerticesTextureVerticesNormalsAndFaceInOrder() {
        Model model = new Model();
        model.vertices.add(new Vector3f(1.0f, 2.0f, 3.0f));
        model.vertices.add(new Vector3f(-0.5f, 0.25f, 4.0f));
        model.vertices.add(new Vector3f(0.0f, -0.0f, 1.5f));
        model.textureVertices.add(new Vector2f(0.25f, 0.5f));
        model.textureVertices.add(new Vector2f(0.75f, 1.0f));
        model.normals.add(new Vector3f(1.0f, 0.0f, 0.0f));
        model.polygons.add(new Polygon(ints(0, 1, 2), ints(0, 1, 0), ints(0, 0, 0)));

        String expected = """
                v 1.0 2.0 3.0
                v -0.5 0.25 4.0
                v 0.0 -0.0 1.5
                vt 0.25 0.5
                vt 0.75 1.0
                vn 1.0 0.0 0.0
                f 1/1/1 2/2/1 3/1/1
                """;
        assertEquals(expected, ObjWriter.write(model));
    }

    @Test
    void writesAllFourFaceFormatsInOneModel() {
        Model model = new Model();
        model.vertices.addAll(List.of(
                new Vector3f(0.0f, 0.0f, 0.0f),
                new Vector3f(1.0f, 0.0f, 0.0f),
                new Vector3f(1.0f, 1.0f, 0.0f),
                new Vector3f(0.0f, 1.0f, 0.0f)));
        model.textureVertices.addAll(List.of(
                new Vector2f(0.0f, 0.0f),
                new Vector2f(1.0f, 0.0f),
                new Vector2f(1.0f, 1.0f),
                new Vector2f(0.0f, 1.0f)));
        model.normals.add(new Vector3f(0.0f, 0.0f, 1.0f));

        model.polygons.add(new Polygon(ints(0, 1, 2), ints(0, 1, 2), ints(0, 0, 0)));       // v/vt/vn
        model.polygons.add(new Polygon(ints(0, 1, 2, 3), ints(0, 1, 2, 3), null));          // v/vt
        model.polygons.add(new Polygon(ints(0, 1, 2), null, ints(0, 0, 0)));                 // v//vn
        model.polygons.add(new Polygon(ints(0, 1, 2, 3)));                                   // v

        String expected = """
                v 0.0 0.0 0.0
                v 1.0 0.0 0.0
                v 1.0 1.0 0.0
                v 0.0 1.0 0.0
                vt 0.0 0.0
                vt 1.0 0.0
                vt 1.0 1.0
                vt 0.0 1.0
                vn 0.0 0.0 1.0
                f 1/1/1 2/2/1 3/3/1
                f 1/1 2/2 3/3 4/4
                f 1//1 2//1 3//1
                f 1 2 3 4
                """;
        assertEquals(expected, ObjWriter.write(model));
    }

    @Test
    void treatsEmptyAttributeListsAsAbsent() {
        Model model = triangleModel();
        model.polygons.add(new Polygon(ints(0, 1, 2), new ArrayList<>(), new ArrayList<>()));

        String expected = """
                v 0.0 0.0 0.0
                v 1.0 0.0 0.0
                v 0.0 1.0 0.0
                f 1 2 3
                """;
        assertEquals(expected, ObjWriter.write(model));
    }

    @Test
    void writesUnreferencedDefinitions() {
        Model model = triangleModel();
        model.textureVertices.add(new Vector2f(0.5f, 0.5f));
        model.normals.add(new Vector3f(0.0f, 0.0f, 1.0f));
        model.polygons.add(new Polygon(ints(0, 1, 2)));

        String expected = """
                v 0.0 0.0 0.0
                v 1.0 0.0 0.0
                v 0.0 1.0 0.0
                vt 0.5 0.5
                vn 0.0 0.0 1.0
                f 1 2 3
                """;
        assertEquals(expected, ObjWriter.write(model));
    }

    @Test
    void writesHexagonFaceWithAllIndices() {
        String written = ObjWriter.write(loadFixture("test05.obj"));
        assertTrue(written.endsWith("f 1 2 3 4 5 6\n"), "шестиугольная грань должна быть записана целиком");
    }

    @Test
    void linesHaveNoTrailingWhitespaceAndNonEmptyTextEndsWithNewline() {
        String written = ObjWriter.write(loadFixture("caracal_cube.obj"));
        assertTrue(written.endsWith("\n"));
        assertFalse(written.contains("\r"), "writer использует только \\n");
        for (String line : written.split("\n")) {
            assertFalse(line.isEmpty(), "в выводе не должно быть пустых строк");
            assertFalse(line.endsWith(" "), "хвостовые пробелы не допускаются: '" + line + "'");
            assertFalse(line.endsWith("\t"), "хвостовые табуляции не допускаются: '" + line + "'");
        }
    }

    @Test
    void usesInvariantFloatFormattingRegardlessOfDefaultLocale() {
        Locale previous = Locale.getDefault();
        try {
            Locale.setDefault(Locale.FRANCE);
            Model model = new Model();
            model.vertices.add(new Vector3f(1.5f, -0.25f, 1234.5f));

            String written = ObjWriter.write(model);

            assertEquals("v 1.5 -0.25 1234.5\n", written);
            assertFalse(written.contains("1,5"), "десятичный разделитель не должен зависеть от локали");
            assertFalse(written.contains("0,25"));
        } finally {
            Locale.setDefault(previous);
        }
    }

    // ---------- Roundtrip фикстур ----------

    @ParameterizedTest(name = "{0}")
    @MethodSource("fixtureNames")
    void fixtureSurvivesWriteAndReadRoundTrip(String fileName) {
        Model original = loadFixture(fileName);

        String written = ObjWriter.write(original);

        assertFalse(written.isEmpty(), "запись не должна быть пустой");
        assertTrue(written.endsWith("\n"), "непустой текст должен заканчиваться переводом строки");

        Model reread = ObjReader.read(written);
        assertModelsEqual(original, reread);
        assertEquals(written, ObjWriter.write(reread), "повторная запись должна быть стабильной");
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({
            "caracal_cube.obj, 12",
            "test02.obj, 2",
            "test03.obj, 1",
            "test04.obj, 2",
            "test05.obj, 4",
            "test06.obj, 4",
            "test07.obj, 2",
            "loading_test.obj, 2",
            "torus.obj, 576",
            "teapot_no_uv.obj, 992",
            "triangle.obj, 1"
    })
    void triangulatedFixtureSurvivesRoundTrip(String fileName, int expectedTriangles) {
        Model source = loadFixture(fileName);
        TriangulatedModel triangulated = TriangulationAlgorithms.triangulate(source);

        assertEquals(expectedTriangles, triangulated.getPolygonCount(), "треугольников после триангуляции");

        String written = ObjWriter.write(triangulated);
        Model reread = ObjReader.read(written);

        assertEquals(expectedTriangles, reread.getPolygonCount(), "полигонов после roundtrip");
        assertTrue(reread.isTriangulated(), "после roundtrip все грани должны быть треугольными");
        assertModelsEqual(triangulated, reread);
        for (Polygon triangle : reread.polygons) {
            assertEquals(3, triangle.vertexIndices.size(), "каждая грань после roundtrip — треугольник");
        }
        assertEquals(written, ObjWriter.write(reread), "повторная запись триангулированной модели стабильна");
    }

    @Test
    void triangulatedFaceLinesUseExpectedFormats() {
        assertFaceLinesMatch("caracal_cube.obj", "^f( \\d+/\\d+/\\d+){3}$");
        assertFaceLinesMatch("torus.obj", "^f( \\d+/\\d+){3}$");
        assertFaceLinesMatch("test07.obj", "^f( \\d+/\\d+){3}$");
        assertFaceLinesMatch("triangle.obj", "^f( \\d+/\\d+){3}$");
        assertFaceLinesMatch("teapot_no_uv.obj", "^f( \\d+){3}$");
        assertFaceLinesMatch("test05.obj", "^f( \\d+){3}$");
    }

    private static void assertFaceLinesMatch(String fileName, String regex) {
        Model source = loadFixture(fileName);
        String written = ObjWriter.write(TriangulationAlgorithms.triangulate(source));
        Pattern pattern = Pattern.compile(regex);

        List<String> faceLines = written.lines().filter(line -> line.startsWith("f ")).toList();
        assertFalse(faceLines.isEmpty(), "в выводе должны быть строки граней");
        for (String line : faceLines) {
            assertTrue(pattern.matcher(line).matches(), "неожиданный формат грани: '" + line + "'");
        }
    }

    @Test
    void trickyFloatValuesRoundTripExactly() {
        Model model = new Model();
        model.vertices.addAll(List.of(
                new Vector3f(0.1f, -1.0e-5f, 123456.79f),
                new Vector3f(Float.MAX_VALUE, Float.MIN_VALUE, -0.0f),
                new Vector3f(3.1415927f, 2.7182817f, 1.0e10f)));
        model.textureVertices.add(new Vector2f(0.33333334f, 0.6666667f));
        model.normals.add(new Vector3f(0.70710677f, 0.0f, -0.70710677f));
        model.polygons.add(new Polygon(ints(0, 1, 2), ints(0, 0, 0), ints(0, 0, 0)));

        Model reread = ObjReader.read(ObjWriter.write(model));

        assertModelsEqual(model, reread);
    }

    // ---------- Запись в файл ----------

    @Test
    void writesToFileInUtf8(@TempDir Path tempDir) throws IOException {
        Model model = loadFixture("caracal_cube.obj");
        Path output = tempDir.resolve("caracal_cube_out.obj");

        ObjWriter.write(model, output);

        assertTrue(Files.exists(output), "файл результата должен быть создан");
        String fileContent = Files.readString(output, StandardCharsets.UTF_8);
        assertEquals(ObjWriter.write(model), fileContent);
        assertModelsEqual(model, ObjReader.read(fileContent));
    }

    @Test
    void writesEmptyModelToEmptyFile(@TempDir Path tempDir) throws IOException {
        Path output = tempDir.resolve("empty.obj");

        ObjWriter.write(new Model(), output);

        assertTrue(Files.exists(output), "файл результата должен быть создан");
        assertEquals("", Files.readString(output, StandardCharsets.UTF_8));
    }

    @Test
    void doesNotCreateFileWhenModelIsInvalid(@TempDir Path tempDir) {
        Model invalid = triangleModel();
        invalid.polygons.add(new Polygon(ints(0, 1, 99)));
        Path output = tempDir.resolve("invalid.obj");

        assertThrows(IllegalArgumentException.class, () -> ObjWriter.write(invalid, output));
        assertFalse(Files.exists(output), "при ошибке валидации файл создаваться не должен");
    }

    // ---------- Валидация модели и индексов ----------

    @Test
    void rejectsNullModelAndNullPath() {
        assertThrows(IllegalArgumentException.class, () -> ObjWriter.write(null));
        assertThrows(IllegalArgumentException.class, () -> ObjWriter.write(triangleModel(), null));
    }

    @Test
    void rejectsNullPolygon() {
        Model model = triangleModel();
        model.polygons.add(null);

        assertThrows(IllegalArgumentException.class, () -> ObjWriter.write(model));
    }

    @Test
    void rejectsNullOrEmptyVertexIndices() {
        Model nullIndices = triangleModel();
        nullIndices.polygons.add(new Polygon(null));
        assertThrows(IllegalArgumentException.class, () -> ObjWriter.write(nullIndices));

        Model emptyIndices = triangleModel();
        emptyIndices.polygons.add(new Polygon(new ArrayList<>()));
        assertThrows(IllegalArgumentException.class, () -> ObjWriter.write(emptyIndices));
    }

    @Test
    void rejectsOutOfRangeNegativeAndNullVertexIndices() {
        Model outOfRange = triangleModel();
        outOfRange.polygons.add(new Polygon(ints(0, 1, 3)));
        assertThrows(IllegalArgumentException.class, () -> ObjWriter.write(outOfRange));

        Model negative = triangleModel();
        negative.polygons.add(new Polygon(ints(-1, 0, 1)));
        assertThrows(IllegalArgumentException.class, () -> ObjWriter.write(negative));

        Model nullElement = triangleModel();
        nullElement.polygons.add(new Polygon(ints(0, (Integer) null, 1)));
        assertThrows(IllegalArgumentException.class, () -> ObjWriter.write(nullElement));

        Model noVertices = new Model();
        noVertices.polygons.add(new Polygon(ints(0, 1, 2)));
        assertThrows(IllegalArgumentException.class, () -> ObjWriter.write(noVertices));
    }

    @Test
    void rejectsInvalidTextureIndices() {
        Model outOfRange = triangleModel();
        outOfRange.textureVertices.add(new Vector2f(0.0f, 0.0f));
        outOfRange.polygons.add(new Polygon(ints(0, 1, 2), ints(0, 1, 1), null));
        assertThrows(IllegalArgumentException.class, () -> ObjWriter.write(outOfRange));

        Model negative = triangleModel();
        negative.textureVertices.add(new Vector2f(0.0f, 0.0f));
        negative.polygons.add(new Polygon(ints(0, 1, 2), ints(-1, 0, 0), null));
        assertThrows(IllegalArgumentException.class, () -> ObjWriter.write(negative));

        Model nullElement = triangleModel();
        nullElement.textureVertices.add(new Vector2f(0.0f, 0.0f));
        nullElement.polygons.add(new Polygon(ints(0, 1, 2), ints(0, (Integer) null, 0), null));
        assertThrows(IllegalArgumentException.class, () -> ObjWriter.write(nullElement));

        Model missingDefinitions = triangleModel();
        missingDefinitions.polygons.add(new Polygon(ints(0, 1, 2), ints(0, 0, 0), null));
        assertThrows(IllegalArgumentException.class, () -> ObjWriter.write(missingDefinitions));
    }

    @Test
    void rejectsInvalidNormalIndices() {
        Model outOfRange = triangleModel();
        outOfRange.normals.add(new Vector3f(0.0f, 0.0f, 1.0f));
        outOfRange.polygons.add(new Polygon(ints(0, 1, 2), null, ints(0, 1, 1)));
        assertThrows(IllegalArgumentException.class, () -> ObjWriter.write(outOfRange));

        Model negative = triangleModel();
        negative.normals.add(new Vector3f(0.0f, 0.0f, 1.0f));
        negative.polygons.add(new Polygon(ints(0, 1, 2), null, ints(-1, 0, 0)));
        assertThrows(IllegalArgumentException.class, () -> ObjWriter.write(negative));

        Model nullElement = triangleModel();
        nullElement.normals.add(new Vector3f(0.0f, 0.0f, 1.0f));
        nullElement.polygons.add(new Polygon(ints(0, 1, 2), null, ints(0, (Integer) null, 0)));
        assertThrows(IllegalArgumentException.class, () -> ObjWriter.write(nullElement));

        Model missingDefinitions = triangleModel();
        missingDefinitions.polygons.add(new Polygon(ints(0, 1, 2), null, ints(0, 0, 0)));
        assertThrows(IllegalArgumentException.class, () -> ObjWriter.write(missingDefinitions));
    }

    @Test
    void rejectsIncompleteAttributeLists() {
        // Непустой, но неполный список — ошибка, данные не отбрасываются молча.
        Model shortTexture = triangleModel();
        shortTexture.textureVertices.addAll(List.of(new Vector2f(0.0f, 0.0f), new Vector2f(1.0f, 0.0f)));
        shortTexture.polygons.add(new Polygon(ints(0, 1, 2), ints(0, 1), null));
        assertThrows(IllegalArgumentException.class, () -> ObjWriter.write(shortTexture));

        Model longTexture = triangleModel();
        longTexture.textureVertices.addAll(List.of(
                new Vector2f(0.0f, 0.0f), new Vector2f(1.0f, 0.0f),
                new Vector2f(1.0f, 1.0f), new Vector2f(0.0f, 1.0f)));
        longTexture.polygons.add(new Polygon(ints(0, 1, 2), ints(0, 1, 2, 3), null));
        assertThrows(IllegalArgumentException.class, () -> ObjWriter.write(longTexture));

        Model shortNormals = triangleModel();
        shortNormals.normals.addAll(List.of(new Vector3f(0.0f, 0.0f, 1.0f), new Vector3f(0.0f, 1.0f, 0.0f)));
        shortNormals.polygons.add(new Polygon(ints(0, 1, 2), null, ints(0, 1)));
        assertThrows(IllegalArgumentException.class, () -> ObjWriter.write(shortNormals));

        Model longNormals = triangleModel();
        longNormals.normals.addAll(List.of(
                new Vector3f(0.0f, 0.0f, 1.0f), new Vector3f(0.0f, 1.0f, 0.0f),
                new Vector3f(1.0f, 0.0f, 0.0f), new Vector3f(0.0f, 0.0f, -1.0f)));
        longNormals.polygons.add(new Polygon(ints(0, 1, 2), null, ints(0, 1, 2, 3)));
        assertThrows(IllegalArgumentException.class, () -> ObjWriter.write(longNormals));
    }

    @Test
    void rejectsNullEntriesInDefinitions() {
        Model nullVertex = triangleModel();
        nullVertex.vertices.add(null);
        assertThrows(IllegalArgumentException.class, () -> ObjWriter.write(nullVertex));

        Model nullTexture = triangleModel();
        nullTexture.textureVertices.add(null);
        assertThrows(IllegalArgumentException.class, () -> ObjWriter.write(nullTexture));

        Model nullNormal = triangleModel();
        nullNormal.normals.add(null);
        assertThrows(IllegalArgumentException.class, () -> ObjWriter.write(nullNormal));
    }

    @Test
    void allowsPolygonWithOneOrTwoVertices() {
        // Writer не навязывает минимум в три вершины: полигон с 1–2 вершинами
        // записывается как есть (такие полигоны могут остаться после
        // триангуляции вырожденных граней).
        Model model = new Model();
        model.vertices.addAll(List.of(
                new Vector3f(0.0f, 0.0f, 0.0f),
                new Vector3f(1.0f, 0.0f, 0.0f)));
        model.polygons.add(new Polygon(ints(0, 1)));

        assertEquals("""
                v 0.0 0.0 0.0
                v 1.0 0.0 0.0
                f 1 2
                """, ObjWriter.write(model));
    }
}
