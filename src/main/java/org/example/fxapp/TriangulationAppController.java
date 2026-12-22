package org.example.fxapp;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TextArea;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import org.example.TriangulationAlgorithms;
import org.example.dataTypes.Model;
import org.example.dataTypes.TriangulatedModel;
import org.example.objreader.ObjReader;
import org.example.objwriter.ObjWriter;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Контроллер окна: загрузка OBJ через {@link ObjReader}, триангуляция модели
 * и сохранение результата через {@link ObjWriter}.
 */
public class TriangulationAppController {

    @FXML
    private TextArea infoArea;

    @FXML
    private Label statusLabel;

    @FXML
    private MenuItem openMenuItem;

    @FXML
    private MenuItem triangulateMenuItem;

    @FXML
    private MenuItem saveMenuItem;

    @FXML
    private MenuItem exitMenuItem;

    @FXML
    private Button triangulateButton;

    @FXML
    private Button saveButton;

    private File lastDirectory;
    private String loadedFileName;
    private Model sourceModel;
    private TriangulatedModel triangulatedModel;

    @FXML
    private void initialize() {
        openMenuItem.setAccelerator(new KeyCodeCombination(KeyCode.O, KeyCombination.SHORTCUT_DOWN));
        triangulateMenuItem.setAccelerator(new KeyCodeCombination(KeyCode.T, KeyCombination.SHORTCUT_DOWN));
        saveMenuItem.setAccelerator(new KeyCodeCombination(KeyCode.S, KeyCombination.SHORTCUT_DOWN));
        exitMenuItem.setAccelerator(new KeyCodeCombination(KeyCode.Q, KeyCombination.SHORTCUT_DOWN));

        infoArea.setText("""
                Загрузите OBJ-модель через «Файл → Открыть OBJ...».
                Затем нажмите «Модель → Триангулировать» и сохраните результат
                через «Файл → Сохранить триангулированную модель...».

                Триангуляция выполняется простейшим алгоритмом «веером» из первой
                вершины полигона: n-угольник разбивается на n - 2 треугольника.
                Вершины, текстурные вершины и нормали не изменяются.
                """);
        updateActionAvailability(false);
    }

    @FXML
    private void onOpenObj() {
        FileChooser fileChooser = createFileChooser("Открыть OBJ-модель");
        File file = fileChooser.showOpenDialog(getWindow());
        if (file == null) {
            return;
        }

        try {
            String fileContent = Files.readString(file.toPath(), StandardCharsets.UTF_8);
            Model model = ObjReader.read(fileContent);

            sourceModel = model;
            triangulatedModel = null;
            loadedFileName = file.getName();
            lastDirectory = file.getParentFile();

            infoArea.setText(formatSourceInfo(model));
            statusLabel.setText("Модель загружена: " + file.getAbsolutePath());
            updateActionAvailability(true);
        } catch (IOException exception) {
            showError("Не удалось прочитать файл", exception.getMessage());
        } catch (RuntimeException exception) {
            showError("Не удалось разобрать OBJ-файл", exception.getMessage());
        }
    }

    @FXML
    private void onTriangulate() {
        if (sourceModel == null) {
            return;
        }

        try {
            triangulatedModel = TriangulationAlgorithms.triangulate(sourceModel);
            infoArea.setText(formatResultInfo(sourceModel, triangulatedModel));
            statusLabel.setText("Триангуляция выполнена: полигонов "
                    + triangulatedModel.getPolygonCount() + ", треугольников "
                    + triangulatedModel.getTriangleCount() + ".");
            saveMenuItem.setDisable(false);
            saveButton.setDisable(false);
        } catch (RuntimeException exception) {
            showError("Не удалось триангулировать модель", exception.getMessage());
        }
    }

    @FXML
    private void onSaveObj() {
        if (triangulatedModel == null) {
            showWarning("Сначала загрузите и триангулируйте модель.");
            return;
        }

        FileChooser fileChooser = createFileChooser("Сохранить триангулированную модель");
        if (loadedFileName != null) {
            fileChooser.setInitialFileName(suggestSaveName(loadedFileName));
        }
        File file = fileChooser.showSaveDialog(getWindow());
        if (file == null) {
            return;
        }

        try {
            ObjWriter.write(triangulatedModel, file.toPath());
            lastDirectory = file.getParentFile();
            statusLabel.setText("Модель сохранена: " + file.getAbsolutePath());
        } catch (IOException exception) {
            showError("Не удалось сохранить файл", exception.getMessage());
        } catch (RuntimeException exception) {
            showError("Не удалось записать OBJ-модель", exception.getMessage());
        }
    }

    @FXML
    private void onExit() {
        Platform.exit();
    }

    private FileChooser createFileChooser(String title) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle(title);
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("OBJ-модели (*.obj)", "*.obj"));
        if (lastDirectory != null && lastDirectory.isDirectory()) {
            fileChooser.setInitialDirectory(lastDirectory);
        }
        return fileChooser;
    }

    private String suggestSaveName(String fileName) {
        String baseName = fileName.replaceFirst("(?i)\\.obj$", "");
        return baseName + "_triangulated.obj";
    }

    private void updateActionAvailability(boolean modelLoaded) {
        triangulateMenuItem.setDisable(!modelLoaded);
        triangulateButton.setDisable(!modelLoaded);
        saveMenuItem.setDisable(true);
        saveButton.setDisable(true);
    }

    private String formatSourceInfo(Model model) {
        return "Файл: " + loadedFileName + "\n\n"
                + "Исходная модель:\n"
                + "  вершин: " + model.getVertexCount() + "\n"
                + "  текстурных вершин: " + model.textureVertices.size() + "\n"
                + "  нормалей: " + model.normals.size() + "\n"
                + "  полигонов: " + model.getPolygonCount() + "\n"
                + "  все полигоны - треугольники: " + yesNo(model.isTriangulated()) + "\n\n"
                + "Нажмите «Триангулировать», чтобы получить модель из треугольников.";
    }

    private String formatResultInfo(Model source, TriangulatedModel result) {
        return "Файл: " + loadedFileName + "\n\n"
                + "Исходная модель:\n"
                + "  вершин: " + source.getVertexCount() + "\n"
                + "  текстурных вершин: " + source.textureVertices.size() + "\n"
                + "  нормалей: " + source.normals.size() + "\n"
                + "  полигонов: " + source.getPolygonCount() + "\n\n"
                + "После триангуляции:\n"
                + "  вершин: " + result.getVertexCount() + "\n"
                + "  текстурных вершин: " + result.textureVertices.size() + "\n"
                + "  нормалей: " + result.normals.size() + "\n"
                + "  полигонов: " + result.getPolygonCount()
                + " (треугольников: " + result.getTriangleCount() + ")\n"
                + "  исходных полигонов: " + result.getSourcePolygonCount() + "\n"
                + "  все полигоны — треугольники: " + yesNo(result.isTriangulated()) + "\n\n"
                + "Теперь модель можно сохранить в OBJ и открыть в сторонней программе.";
    }

    private String yesNo(boolean value) {
        return value ? "да" : "нет";
    }

    private Window getWindow() {
        return infoArea.getScene() == null ? null : infoArea.getScene().getWindow();
    }

    private void showError(String header, String content) {
        showAlert(Alert.AlertType.ERROR, header, content);
    }

    private void showWarning(String content) {
        showAlert(Alert.AlertType.WARNING, "Внимание", content);
    }

    private void showAlert(Alert.AlertType alertType, String header, String content) {
        Alert alert = new Alert(alertType);
        alert.setTitle("Triangulation util");
        alert.setHeaderText(header);
        alert.setContentText(content == null ? "" : content);
        if (getWindow() != null) {
            alert.initOwner(getWindow());
        }
        alert.showAndWait();
    }
}
