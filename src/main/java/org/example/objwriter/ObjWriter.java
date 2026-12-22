package org.example.objwriter;

import org.example.dataTypes.Model;
import org.example.dataTypes.Polygon;
import org.example.dataTypes.Vector2f;
import org.example.dataTypes.Vector3f;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Минимальная запись полигональной модели в текстовый формат Wavefront OBJ.
 * <p>
 * Порядок блоков: {@code v}, {@code vt}, {@code vn}, {@code f}; заголовки и
 * комментарии не пишутся. Числа выводятся через {@link Float#toString(float)},
 * поэтому результат не зависит от локали. Строки разделяются символом {@code \n};
 * если текст непустой, он завершается переводом строки. Для пустой модели
 * возвращается пустая строка.
 * <p>
 * Формат грани определяется наличием полных списков индексов:
 * <ul>
 *     <li>нет полного списка текстурных и нормальных индексов — {@code f v v ...};</li>
 *     <li>есть только полный список текстурных индексов — {@code f v/vt ...};</li>
 *     <li>есть только полный список нормальных индексов — {@code f v//vn ...};</li>
 *     <li>есть оба полных списка — {@code f v/vt/vn ...}.</li>
 * </ul>
 * Пустой или {@code null}-список индексов означает отсутствие привязки у грани.
 * Непустой, но неполный список (его размер не совпадает с числом вершин грани)
 * считается ошибкой модели: данные не отбрасываются молча.
 * <p>
 * Индексы в модели нумеруются с нуля; в файл они записываются с прибавлением
 * единицы, как требует формат OBJ.
 */
public final class ObjWriter {

    private ObjWriter() {
    }

    /**
     * Сериализует модель в текст OBJ.
     *
     * @param model модель; {@code null}-поля коллекций трактуются как пустые
     * @return текст OBJ (пустая строка для пустой модели)
     * @throws IllegalArgumentException если модель или её индексы некорректны
     */
    public static String write(Model model) {
        if (model == null) {
            throw new IllegalArgumentException("Модель не может быть null.");
        }

        final List<Vector3f> vertices = model.vertices == null ? List.of() : model.vertices;
        final List<Vector2f> textureVertices = model.textureVertices == null ? List.of() : model.textureVertices;
        final List<Vector3f> normals = model.normals == null ? List.of() : model.normals;
        final List<Polygon> polygons = model.polygons == null ? List.of() : model.polygons;

        final StringBuilder out = new StringBuilder();

        for (int i = 0; i < vertices.size(); i++) {
            final Vector3f vertex = vertices.get(i);
            if (vertex == null) {
                throw new IllegalArgumentException("Вершина с индексом " + i + " равна null.");
            }
            out.append("v ")
                    .append(Float.toString(vertex.x)).append(' ')
                    .append(Float.toString(vertex.y)).append(' ')
                    .append(Float.toString(vertex.z)).append('\n');
        }

        for (int i = 0; i < textureVertices.size(); i++) {
            final Vector2f textureVertex = textureVertices.get(i);
            if (textureVertex == null) {
                throw new IllegalArgumentException("Текстурная вершина с индексом " + i + " равна null.");
            }
            out.append("vt ")
                    .append(Float.toString(textureVertex.x)).append(' ')
                    .append(Float.toString(textureVertex.y)).append('\n');
        }

        for (int i = 0; i < normals.size(); i++) {
            final Vector3f normal = normals.get(i);
            if (normal == null) {
                throw new IllegalArgumentException("Нормаль с индексом " + i + " равна null.");
            }
            out.append("vn ")
                    .append(Float.toString(normal.x)).append(' ')
                    .append(Float.toString(normal.y)).append(' ')
                    .append(Float.toString(normal.z)).append('\n');
        }

        for (int i = 0; i < polygons.size(); i++) {
            final Polygon polygon = polygons.get(i);
            validatePolygon(polygon, i, vertices.size(), textureVertices.size(), normals.size());
            appendFace(out, polygon);
        }

        return out.toString();
    }

    /**
     * Записывает модель в файл в кодировке UTF-8.
     * <p>
     * Родительский каталог должен существовать; файл перезаписывается.
     *
     * @param model модель; {@code null}-поля коллекций трактуются как пустые
     * @param path  путь к выходному файлу
     * @throws IllegalArgumentException если модель, её индексы или путь некорректны
     * @throws IOException              если не удалось записать файл
     */
    public static void write(Model model, Path path) throws IOException {
        final String content = write(model);
        if (path == null) {
            throw new IllegalArgumentException("Путь к файлу не может быть null.");
        }
        Files.writeString(path, content, StandardCharsets.UTF_8);
    }

    private static void validatePolygon(Polygon polygon,
                                        int polygonIndex,
                                        int vertexCount,
                                        int textureVertexCount,
                                        int normalCount) {
        if (polygon == null) {
            throw new IllegalArgumentException("Полигон с индексом " + polygonIndex + " равен null.");
        }

        final List<Integer> vertexIndices = polygon.vertexIndices;
        if (vertexIndices == null || vertexIndices.isEmpty()) {
            throw new IllegalArgumentException(
                    "Полигон " + polygonIndex + ": список индексов вершин пуст или равен null.");
        }
        validateIndices(vertexIndices, vertexCount, "вершины", polygonIndex);

        final List<Integer> textureIndices = polygon.textureVertexIndices;
        if (textureIndices != null && !textureIndices.isEmpty()) {
            if (textureIndices.size() != vertexIndices.size()) {
                throw new IllegalArgumentException("Полигон " + polygonIndex
                        + ": число текстурных индексов (" + textureIndices.size()
                        + ") не совпадает с числом вершин грани (" + vertexIndices.size() + ").");
            }
            validateIndices(textureIndices, textureVertexCount, "текстурной вершины", polygonIndex);
        }

        final List<Integer> normalIndices = polygon.normalIndices;
        if (normalIndices != null && !normalIndices.isEmpty()) {
            if (normalIndices.size() != vertexIndices.size()) {
                throw new IllegalArgumentException("Полигон " + polygonIndex
                        + ": число нормальных индексов (" + normalIndices.size()
                        + ") не совпадает с числом вершин грани (" + vertexIndices.size() + ").");
            }
            validateIndices(normalIndices, normalCount, "нормали", polygonIndex);
        }
    }

    private static void validateIndices(List<Integer> indices, int availableCount, String kind, int polygonIndex) {
        for (int i = 0; i < indices.size(); i++) {
            final Integer index = indices.get(i);
            if (index == null) {
                throw new IllegalArgumentException(
                        "Полигон " + polygonIndex + ": индекс " + kind + " #" + i + " равен null.");
            }
            if (index < 0 || index >= availableCount) {
                throw new IllegalArgumentException("Полигон " + polygonIndex + ": индекс " + kind + " " + index
                        + " вне допустимого диапазона (доступно " + availableCount + ").");
            }
        }
    }

    private static void appendFace(StringBuilder out, Polygon polygon) {
        final List<Integer> vertexIndices = polygon.vertexIndices;
        final List<Integer> textureIndices = polygon.textureVertexIndices;
        final List<Integer> normalIndices = polygon.normalIndices;

        final boolean hasTexture = textureIndices != null && !textureIndices.isEmpty();
        final boolean hasNormals = normalIndices != null && !normalIndices.isEmpty();

        out.append('f');
        for (int i = 0; i < vertexIndices.size(); i++) {
            out.append(' ').append(vertexIndices.get(i) + 1);
            if (hasTexture) {
                out.append('/').append(textureIndices.get(i) + 1);
                if (hasNormals) {
                    out.append('/').append(normalIndices.get(i) + 1);
                }
            } else if (hasNormals) {
                out.append("//").append(normalIndices.get(i) + 1);
            }
        }
        out.append('\n');
    }
}
