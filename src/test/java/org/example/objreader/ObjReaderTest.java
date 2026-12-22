package org.example.objreader;

import org.example.dataTypes.Model;
import org.example.dataTypes.Polygon;
import org.example.dataTypes.Vector2f;
import org.example.dataTypes.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Тесты адаптированного {@link ObjReader}: чтение фикстур курса, разбор
 * v/vt/vn/f, устойчивость к пробельным символам и сообщения об ошибках.
 * <p>
 * Исходный класс и тесты взяты из hojik1/CGVSU (Task3/ObjReaderInitial).
 */
class ObjReaderTest {

    // ---------- Вспомогательные методы ----------

    private static String readResource(String fileName) {
        InputStream stream = ObjReaderTest.class.getResourceAsStream("/models/" + fileName);
        assertNotNull(stream, "Не найден тестовый ресурс /models/" + fileName);
        try (InputStream in = stream) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Не удалось прочитать /models/" + fileName, e);
        }
    }

    private static Model readFixture(String fileName) {
        return ObjReader.read(readResource(fileName));
    }

    private static ArrayList<String> words(String... values) {
        return new ArrayList<>(Arrays.asList(values));
    }

    private static void assertVector3fEquals(float x, float y, float z, Vector3f actual) {
        assertNotNull(actual);
        assertEquals(Float.floatToIntBits(x), Float.floatToIntBits(actual.x), "x");
        assertEquals(Float.floatToIntBits(y), Float.floatToIntBits(actual.y), "y");
        assertEquals(Float.floatToIntBits(z), Float.floatToIntBits(actual.z), "z");
    }

    private static void assertVector2fEquals(float x, float y, Vector2f actual) {
        assertNotNull(actual);
        assertEquals(Float.floatToIntBits(x), Float.floatToIntBits(actual.x), "x");
        assertEquals(Float.floatToIntBits(y), Float.floatToIntBits(actual.y), "y");
    }

    // ---------- Чтение фикстур ----------

    @ParameterizedTest(name = "{0}")
    @CsvSource({
            "caracal_cube.obj, 8, 24, 6, 6",
            "test02.obj, 4, 0, 0, 2",
            "test03.obj, 3, 0, 0, 1",
            "test04.obj, 3, 0, 0, 1",
            "test05.obj, 6, 0, 0, 1",
            "test06.obj, 6, 0, 0, 2",
            "test07.obj, 4, 6, 0, 2",
            "loading_test.obj, 4, 6, 0, 2",
            "torus.obj, 288, 325, 0, 288",
            "teapot_no_uv.obj, 530, 0, 0, 512",
            "triangle.obj, 3, 3, 0, 1"
    })
    void readsFixtureWithExpectedCounts(String fileName,
                                        int expectedVertices,
                                        int expectedTextureVertices,
                                        int expectedNormals,
                                        int expectedPolygons) {
        Model model = readFixture(fileName);

        assertNotNull(model.vertices);
        assertNotNull(model.textureVertices);
        assertNotNull(model.normals);
        assertNotNull(model.polygons);
        assertEquals(expectedVertices, model.vertices.size(), "вершин");
        assertEquals(expectedTextureVertices, model.textureVertices.size(), "текстурных вершин");
        assertEquals(expectedNormals, model.normals.size(), "нормалей");
        assertEquals(expectedPolygons, model.polygons.size(), "полигонов");
        assertEquals(expectedVertices, model.getVertexCount());
        assertEquals(expectedPolygons, model.getPolygonCount());
    }

    @Test
    void readsCaracalCubeGeometry() {
        Model model = readFixture("caracal_cube.obj");

        assertVector3fEquals(-1.0f, -1.0f, 1.0f, model.vertices.get(0));
        assertVector3fEquals(1.0f, 1.0f, -1.0f, model.vertices.get(7));
        assertVector2fEquals(0.657719f, 0.070615f, model.textureVertices.get(0));
        assertVector2fEquals(0.346502f, 0.773650f, model.textureVertices.get(23));
        assertVector3fEquals(-1.0f, -0.0f, -0.0f, model.normals.get(0));
        assertVector3fEquals(-0.0f, 1.0f, -0.0f, model.normals.get(5));

        assertEquals(6, model.polygons.size());
        for (Polygon polygon : model.polygons) {
            assertEquals(4, polygon.vertexIndices.size(), "куб состоит из четырёхугольников");
            assertEquals(4, polygon.textureVertexIndices.size(), "у каждой грани куба есть UV");
            assertEquals(4, polygon.normalIndices.size(), "у каждой грани куба есть нормали");
        }

        Polygon first = model.polygons.get(0);
        assertEquals(List.of(0, 1, 3, 2), first.vertexIndices);
        assertEquals(List.of(0, 1, 2, 3), first.textureVertexIndices);
        assertEquals(List.of(0, 0, 0, 0), first.normalIndices);

        Polygon last = model.polygons.get(5);
        assertEquals(List.of(7, 3, 1, 5), last.vertexIndices);
        assertEquals(List.of(20, 21, 22, 23), last.textureVertexIndices);
        assertEquals(List.of(5, 5, 5, 5), last.normalIndices);
    }

    @Test
    void readsTorusWithTrailingSpacesAndTextureCoordinates() {
        Model model = readFixture("torus.obj");

        // В файле у 288 строк граней есть хвостовые пробелы; vt заданы тремя числами.
        assertTrue(readResource("torus.obj").contains("f 285/308 286/309 10/322 9/321 \r\n")
                        || readResource("torus.obj").contains("f 285/308 286/309 10/322 9/321 "),
                "фикстура Torus.obj должна содержать хвостовые пробелы");

        assertVector3fEquals(-0.0f, 0.0f, -1.3f, model.vertices.get(0));
        assertVector2fEquals(0.0f, 0.0f, model.textureVertices.get(0));

        for (Polygon polygon : model.polygons) {
            assertEquals(4, polygon.vertexIndices.size(), "каждая грань тора — четырёхугольник");
            assertEquals(4, polygon.textureVertexIndices.size(), "у каждой грани тора есть UV");
            assertTrue(polygon.normalIndices.isEmpty(), "в Torus.obj нет нормалей");
        }

        Polygon first = model.polygons.get(0);
        assertEquals(List.of(0, 1, 13, 12), first.vertexIndices);
        assertEquals(List.of(0, 1, 14, 13), first.textureVertexIndices);

        Polygon last = model.polygons.get(287);
        assertEquals(List.of(287, 276, 0, 11), last.vertexIndices);
        assertEquals(List.of(310, 311, 324, 323), last.textureVertexIndices);
    }

    @Test
    void readsTeapotWithoutUvAndNormals() {
        Model model = readFixture("teapot_no_uv.obj");

        assertVector3fEquals(0.35f, 0.6f, -0.0f, model.vertices.get(0));
        assertVector3fEquals(0.2998f, 0.6f, -0.1276f, model.vertices.get(529));

        long triangles = model.polygons.stream().filter(p -> p.vertexIndices.size() == 3).count();
        long quads = model.polygons.stream().filter(p -> p.vertexIndices.size() == 4).count();
        assertEquals(32, triangles, "треугольных граней");
        assertEquals(480, quads, "четырёхугольных граней");

        for (Polygon polygon : model.polygons) {
            assertTrue(polygon.textureVertexIndices.isEmpty(), "в TeapotNoUV.obj нет UV");
            assertTrue(polygon.normalIndices.isEmpty(), "в TeapotNoUV.obj нет нормалей");
        }

        assertEquals(List.of(0, 5, 6, 1), model.polygons.get(0).vertexIndices);
        assertEquals(List.of(528, 468, 469, 529), model.polygons.get(511).vertexIndices);
    }

    @Test
    void readsTriangleWithTrailingSpaceAndThreeComponentTextureCoordinates() {
        Model model = readFixture("triangle.obj");

        // Строка грани заканчивается пробелом, а vt заданы тремя числами:
        // читаются только первые два (x, y), третье игнорируется.
        assertTrue(readResource("triangle.obj").contains("f 3/3 1/1 2/2 "),
                "фикстура Triangle.obj должна содержать хвостовой пробел в строке грани");

        assertVector3fEquals(0.0f, 0.0f, -0.0f, model.vertices.get(0));
        assertVector3fEquals(1.0f, 0.0f, -0.0f, model.vertices.get(1));
        assertVector3fEquals(0.0f, 1.0f, 0.0f, model.vertices.get(2));

        assertVector2fEquals(0.0f, 0.0f, model.textureVertices.get(0));
        assertVector2fEquals(1.0f, 0.0f, model.textureVertices.get(1));
        assertVector2fEquals(0.0f, 1.0f, model.textureVertices.get(2));

        Polygon face = model.polygons.get(0);
        assertEquals(List.of(2, 0, 1), face.vertexIndices);
        assertEquals(List.of(2, 0, 1), face.textureVertexIndices);
        assertTrue(face.normalIndices.isEmpty());
    }

    @Test
    void parsesFaceIndexListsForSmallFixtures() {
        assertEquals(List.of(List.of(0, 1, 2), List.of(1, 3, 2)), faceVertexIndices("test02.obj"));
        assertEquals(List.of(List.of(0, 1, 2)), faceVertexIndices("test03.obj"));
        assertEquals(List.of(List.of(0, 1, 0, 2)), faceVertexIndices("test04.obj"));
        assertEquals(List.of(List.of(0, 1, 2, 3, 4, 5)), faceVertexIndices("test05.obj"));
        assertEquals(List.of(List.of(0, 1, 4, 5), List.of(1, 2, 3, 4)), faceVertexIndices("test06.obj"));
        assertEquals(List.of(List.of(0, 1, 3), List.of(1, 2, 3)), faceVertexIndices("test07.obj"));
        assertEquals(List.of(List.of(0, 1, 3), List.of(1, 2, 3)), faceVertexIndices("loading_test.obj"));
        assertEquals(List.of(List.of(2, 0, 1)), faceVertexIndices("triangle.obj"));
    }

    private static List<List<Integer>> faceVertexIndices(String fileName) {
        return readFixture(fileName).polygons.stream()
                .map(polygon -> (List<Integer>) polygon.vertexIndices)
                .toList();
    }

    @Test
    void readsTest07TextureIndicesAndIgnoresGroupLines() {
        Model model = readFixture("test07.obj");

        assertEquals(6, model.textureVertices.size());
        assertVector2fEquals(0.0f, 0.0f, model.textureVertices.get(0));
        assertVector2fEquals(1.0f, 1.0f, model.textureVertices.get(4));
        assertVector2fEquals(0.0f, 1.0f, model.textureVertices.get(5));

        Polygon first = model.polygons.get(0);
        assertEquals(List.of(0, 1, 3), first.vertexIndices);
        assertEquals(List.of(0, 1, 2), first.textureVertexIndices);
        assertTrue(first.normalIndices.isEmpty());

        Polygon second = model.polygons.get(1);
        assertEquals(List.of(1, 2, 3), second.vertexIndices);
        assertEquals(List.of(3, 4, 5), second.textureVertexIndices);
        assertTrue(second.normalIndices.isEmpty());
    }

    @Test
    void readsLoadingTestWhereFacesPrecedeVertices() {
        Model model = readFixture("loading_test.obj");

        assertEquals(4, model.vertices.size());
        assertEquals(6, model.textureVertices.size());
        assertTrue(model.normals.isEmpty());

        assertVector3fEquals(0.0f, 0.0f, 0.0f, model.vertices.get(0));
        assertVector3fEquals(1.0f, 1.0f, 0.0f, model.vertices.get(2));
        assertVector3fEquals(0.0f, 1.0f, 0.0f, model.vertices.get(3));

        assertVector2fEquals(0.0f, 0.0f, model.textureVertices.get(0));
        assertVector2fEquals(1.0f, 0.0f, model.textureVertices.get(3));
        assertVector2fEquals(0.0f, 1.0f, model.textureVertices.get(5));

        assertEquals(List.of(0, 1, 3), model.polygons.get(0).vertexIndices);
        assertEquals(List.of(0, 1, 2), model.polygons.get(0).textureVertexIndices);
        assertEquals(List.of(1, 2, 3), model.polygons.get(1).vertexIndices);
        assertEquals(List.of(3, 4, 5), model.polygons.get(1).textureVertexIndices);
        assertTrue(model.polygons.get(0).normalIndices.isEmpty());
        assertTrue(model.polygons.get(1).normalIndices.isEmpty());
    }

    // ---------- Пробельные символы, пустые строки, комментарии ----------

    @Test
    void readsContentWithLeadingTrailingWhitespaceTabsAndBlankLines() {
        String content = "  v 0 0 0  \r\n"
                + "\tv 1 0 0\t\r\n"
                + "\r\n"
                + "   \r\n"
                + "  v 0 1 0  \r\n"
                + "  vt 0 0 \r\n"
                + "\tvt 1 0\t\r\n"
                + " vn 0 0 1 \r\n"
                + "  f 1/1/1 2/2/1 3/1/1  \r\n";

        Model model = ObjReader.read(content);

        assertEquals(3, model.vertices.size());
        assertEquals(2, model.textureVertices.size());
        assertEquals(1, model.normals.size());
        assertEquals(1, model.polygons.size());

        assertVector3fEquals(0.0f, 0.0f, 0.0f, model.vertices.get(0));
        assertVector3fEquals(1.0f, 0.0f, 0.0f, model.vertices.get(1));
        assertVector3fEquals(0.0f, 1.0f, 0.0f, model.vertices.get(2));
        assertVector2fEquals(0.0f, 0.0f, model.textureVertices.get(0));
        assertVector2fEquals(1.0f, 0.0f, model.textureVertices.get(1));
        assertVector3fEquals(0.0f, 0.0f, 1.0f, model.normals.get(0));

        Polygon face = model.polygons.get(0);
        assertEquals(List.of(0, 1, 2), face.vertexIndices);
        assertEquals(List.of(0, 1, 0), face.textureVertexIndices);
        assertEquals(List.of(0, 0, 0), face.normalIndices);
    }

    @Test
    void readsEmptyAndCommentOnlyContentAsEmptyModel() {
        for (String content : List.of("", "# comment\n\n   \n# another comment\n", "   \r\n\t\r\n")) {
            Model model = ObjReader.read(content);
            assertTrue(model.vertices.isEmpty(), "вершин быть не должно");
            assertTrue(model.textureVertices.isEmpty(), "текстурных вершин быть не должно");
            assertTrue(model.normals.isEmpty(), "нормалей быть не должно");
            assertTrue(model.polygons.isEmpty(), "полигонов быть не должно");
        }
    }

    @Test
    void ignoresUnknownDirectivesAndInlineEmptyTokens() {
        String content = "o Cube\n"
                + "g \"Group00\"\n"
                + "s 0\n"
                + "mtllib cube.mtl\n"
                + "usemtl material\n"
                + "v  1  2  3\n"
                + "f 1/1/1 2/2/2 3/3/3\n";

        Model model = ObjReader.read(content);

        assertEquals(1, model.vertices.size());
        assertVector3fEquals(1.0f, 2.0f, 3.0f, model.vertices.get(0));
        assertEquals(1, model.polygons.size());
        // Индексы не проверяются на выход за пределы (это полная задача №1).
        assertEquals(List.of(0, 1, 2), model.polygons.get(0).vertexIndices);
    }

    // ---------- Разбор отдельных методов ----------

    @Test
    void parseVertexParsesThreeCoordinates() {
        Vector3f result = ObjReader.parseVertex(words("1.01", "1.02", "1.03"), 5);
        assertVector3fEquals(1.01f, 1.02f, 1.03f, result);
    }

    @Test
    void parseVertexRejectsInvalidFloatWithExactMessage() {
        ObjReaderException exception = assertThrows(ObjReaderException.class,
                () -> ObjReader.parseVertex(words("ab", "o", "ba"), 10));
        assertEquals("Error parsing OBJ file on line: 10. Failed to parse float value.", exception.getMessage());
    }

    @Test
    void parseVertexRejectsTooFewArgumentsWithExactMessage() {
        ObjReaderException exception = assertThrows(ObjReaderException.class,
                () -> ObjReader.parseVertex(words("1.0", "2.0"), 10));
        assertEquals("Error parsing OBJ file on line: 10. Too few vertex arguments.", exception.getMessage());
    }

    @Test
    void parseVertexIgnoresExtraArguments() {
        // Известное ограничение: проверка лишних аргументов относится к полной
        // задаче №1 и намеренно не реализована — берутся первые три числа.
        Vector3f result = ObjReader.parseVertex(words("1.0", "2.0", "3.0", "4.0"), 10);
        assertVector3fEquals(1.0f, 2.0f, 3.0f, result);
    }

    @Test
    void parseTextureVertexParsesFirstTwoCoordinates() {
        Vector2f result = ObjReader.parseTextureVertex(words("0.25", "0.75", "0.5"), 3);
        assertVector2fEquals(0.25f, 0.75f, result);
    }

    @Test
    void parseTextureVertexReportsErrors() {
        ObjReaderException invalidFloat = assertThrows(ObjReaderException.class,
                () -> ObjReader.parseTextureVertex(words("0.25", "oops"), 7));
        assertEquals("Error parsing OBJ file on line: 7. Failed to parse float value.", invalidFloat.getMessage());

        ObjReaderException tooFew = assertThrows(ObjReaderException.class,
                () -> ObjReader.parseTextureVertex(words("0.25"), 7));
        assertEquals("Error parsing OBJ file on line: 7. Too few texture vertex arguments.", tooFew.getMessage());
    }

    @Test
    void parseNormalParsesThreeCoordinates() {
        Vector3f result = ObjReader.parseNormal(words("0", "0", "1"), 4);
        assertVector3fEquals(0.0f, 0.0f, 1.0f, result);
    }

    @Test
    void parseNormalReportsErrors() {
        ObjReaderException invalidFloat = assertThrows(ObjReaderException.class,
                () -> ObjReader.parseNormal(words("0", "bad", "1"), 8));
        assertEquals("Error parsing OBJ file on line: 8. Failed to parse float value.", invalidFloat.getMessage());

        ObjReaderException tooFew = assertThrows(ObjReaderException.class,
                () -> ObjReader.parseNormal(words("0", "0"), 8));
        assertEquals("Error parsing OBJ file on line: 8. Too few normal arguments.", tooFew.getMessage());
    }

    @Test
    void parseFaceWordParsesAllSupportedIndexForms() {
        ArrayList<Integer> vertexIndices = new ArrayList<>();
        ArrayList<Integer> textureIndices = new ArrayList<>();
        ArrayList<Integer> normalIndices = new ArrayList<>();

        ObjReader.parseFaceWord("1", vertexIndices, textureIndices, normalIndices, 1);
        ObjReader.parseFaceWord("2/3", vertexIndices, textureIndices, normalIndices, 2);
        ObjReader.parseFaceWord("4//5", vertexIndices, textureIndices, normalIndices, 3);
        ObjReader.parseFaceWord("6/7/8", vertexIndices, textureIndices, normalIndices, 4);

        assertEquals(List.of(0, 1, 3, 5), vertexIndices);
        assertEquals(List.of(2, 6), textureIndices);
        assertEquals(List.of(4, 7), normalIndices);
    }

    @Test
    void parseFaceWordRejectsMalformedWords() {
        ObjReaderException tooManyParts = assertThrows(ObjReaderException.class,
                () -> ObjReader.parseFaceWord("1/2/3/4", new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), 11));
        assertEquals("Error parsing OBJ file on line: 11. Invalid element size.", tooManyParts.getMessage());

        ObjReaderException nonIntegerVertex = assertThrows(ObjReaderException.class,
                () -> ObjReader.parseFaceWord("a/2/3", new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), 12));
        assertEquals("Error parsing OBJ file on line: 12. Failed to parse int value.", nonIntegerVertex.getMessage());

        ObjReaderException nonIntegerTexture = assertThrows(ObjReaderException.class,
                () -> ObjReader.parseFaceWord("1/b/3", new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), 13));
        assertEquals("Error parsing OBJ file on line: 13. Failed to parse int value.", nonIntegerTexture.getMessage());

        ObjReaderException nonIntegerNormal = assertThrows(ObjReaderException.class,
                () -> ObjReader.parseFaceWord("1/2/c", new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), 14));
        assertEquals("Error parsing OBJ file on line: 14. Failed to parse int value.", nonIntegerNormal.getMessage());
    }

    @Test
    void parseFaceBuildsPolygonThroughConstructorAndSkipsEmptyTokens() {
        Polygon full = ObjReader.parseFace(words("1/1/1", "2/2/2", "3/3/3"), 5);
        assertEquals(List.of(0, 1, 2), full.vertexIndices);
        assertEquals(List.of(0, 1, 2), full.textureVertexIndices);
        assertEquals(List.of(0, 1, 2), full.normalIndices);

        Polygon vertexOnly = ObjReader.parseFace(words("1", "2", "3"), 6);
        assertEquals(List.of(0, 1, 2), vertexOnly.vertexIndices);
        assertTrue(vertexOnly.textureVertexIndices.isEmpty());
        assertTrue(vertexOnly.normalIndices.isEmpty());

        Polygon normalOnly = ObjReader.parseFace(words("1//1", "2//2", "3//3"), 7);
        assertEquals(List.of(0, 1, 2), normalOnly.vertexIndices);
        assertTrue(normalOnly.textureVertexIndices.isEmpty());
        assertEquals(List.of(0, 1, 2), normalOnly.normalIndices);

        Polygon withEmptyTokens = ObjReader.parseFace(words("1/1", "", "2/2", "3/3"), 8);
        assertEquals(List.of(0, 1, 2), withEmptyTokens.vertexIndices);
        assertEquals(List.of(0, 1, 2), withEmptyTokens.textureVertexIndices);
        assertTrue(withEmptyTokens.normalIndices.isEmpty());
    }

    // ---------- Ошибки чтения и номера строк ----------

    @Test
    void reportsInvalidFloatWithPhysicalLineNumber() {
        String content = "# comment\n"
                + "\n"
                + "  v 0 0 0  \n"
                + "  v 0 oops 0\n";

        ObjReaderException exception = assertThrows(ObjReaderException.class, () -> ObjReader.read(content));
        assertEquals("Error parsing OBJ file on line: 4. Failed to parse float value.", exception.getMessage());
    }

    @Test
    void reportsTooFewArgumentsWithPhysicalLineNumber() {
        ObjReaderException vertex = assertThrows(ObjReaderException.class,
                () -> ObjReader.read("v 0 0 0\n\n  v 1 2  \n"));
        assertEquals("Error parsing OBJ file on line: 3. Too few vertex arguments.", vertex.getMessage());

        ObjReaderException texture = assertThrows(ObjReaderException.class,
                () -> ObjReader.read("# header\nvt 0.5\n"));
        assertEquals("Error parsing OBJ file on line: 2. Too few texture vertex arguments.", texture.getMessage());

        ObjReaderException normal = assertThrows(ObjReaderException.class,
                () -> ObjReader.read("  vn 0 1 \n"));
        assertEquals("Error parsing OBJ file on line: 1. Too few normal arguments.", normal.getMessage());
    }

    @Test
    void reportsMalformedFaceIndices() {
        ObjReaderException nonInteger = assertThrows(ObjReaderException.class,
                () -> ObjReader.read("v 0 0 0\nv 1 0 0\nv 0 1 0\nf 1/1/x 2/2 3/3\n"));
        assertEquals("Error parsing OBJ file on line: 4. Failed to parse int value.", nonInteger.getMessage());

        ObjReaderException invalidSize = assertThrows(ObjReaderException.class,
                () -> ObjReader.read("v 0 0 0\nv 1 0 0\nv 0 1 0\nf 1/1/1/1 2/2/2 3/3/3\n"));
        assertEquals("Error parsing OBJ file on line: 4. Invalid element size.", invalidSize.getMessage());

        ObjReaderException emptyIndex = assertThrows(ObjReaderException.class,
                () -> ObjReader.read("f /1 2 3\n"));
        assertEquals("Error parsing OBJ file on line: 1. Failed to parse int value.", emptyIndex.getMessage());
    }

    @Test
    void storesOutOfRangeAndNegativeIndicesAsIs() {
        // Известное ограничение: проверка выхода индексов и поддержка отрицательных
        // индексов (относительная нумерация OBJ) относятся к полной задаче №1
        // и намеренно не реализованы — индексы сохраняются как есть (минус один).
        Model model = ObjReader.read("v 0 0 0\nv 1 0 0\nv 0 1 0\nf 1 2 99\nf -1 -2 -3\n");

        assertEquals(2, model.polygons.size());
        assertEquals(List.of(0, 1, 98), model.polygons.get(0).vertexIndices);
        assertEquals(List.of(-2, -3, -4), model.polygons.get(1).vertexIndices);
        assertFalse(model.polygons.get(0).vertexIndices.contains(2));
    }
}
