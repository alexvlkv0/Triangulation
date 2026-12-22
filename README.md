# Триангуляция полигональной модели (задача №3)

Проект по компьютерной графике.

## Что сделано

- **Триангуляция «веером»** (`TriangulationAlgorithms.SimpleTriangulation`):
  n-угольник разбивается на n − 2 треугольника соединением первой вершины со
  второй, третьей и т. д.
- **Иерархия моделей**:
  - `Model` — базовый класс: вершины, текстурные вершины, нормали, полигоны,
    общие методы `getVertexCount()`, `getPolygonCount()`, `isTriangulated()`;
  - `TriangulatedModel extends Model` — модель, прошедшая триангуляцию:
    наследует общие поля и методы, копирует геометрию исходной модели,
    дополнительно хранит число исходных полигонов и умеет считать треугольники.

## Структура проекта

```text
src/main/java/
  module-info.java
  org/example/
    TriangulationAlgorithms.java        // веерная триангуляция одного полигона и модели
    dataTypes/
      Model.java                        // базовая модель (общие поля и методы)
      TriangulatedModel.java            // результат триангуляции, наследник Model
      Polygon.java                      // пользовательский класс, не изменялся
      Vector2f.java, Vector3f.java     // заготовки векторов для будущих задач
    objreader/
      ObjReader.java                    // чтение OBJ (адаптация hojik1/CGVSU)
      ObjReaderException.java
    objwriter/
      ObjWriter.java                    // минимальная запись OBJ
    fxapp/
      TriangulationApplication.java     // запуск JavaFX
      TriangulationAppController.java   // открыть / триангулировать / сохранить
  org/example/Test.java                 // пользовательская заготовка, не изменялась
src/main/resources/org/example/fxapp/main.fxml
src/test/java/org/example/
  TriangulationAlgorithmsTest.java      // 30 тестов: веер, UV/нормали, крайние случаи
  TriangulationIntegrationTest.java     // 32 теста: ObjReader → триангуляция → ObjWriter
  dataTypes/ModelTest.java              // 13 тестов: иерархия и инварианты модели
  dataTypes/VectorTest.java             // 5 тестов
  objreader/ObjReaderTest.java          // 36 тестов
  objwriter/ObjWriterTest.java          // 44 теста
src/test/resources/models/              // 11 моделей из 3DModels курса
docs/ui-triangulated.png                // скриншот работающего приложения
```

## Сборка и запуск

Требования: **JDK 25** (проект использует `maven.compiler.source/target = 25` и
JavaFX 25.0.1) и Maven 3.9+. JavaFX и JUnit подтягиваются Maven автоматически.

```powershell
# Тесты (160 штук)
mvn clean test

# Запуск приложения
mvn javafx:run
```

## Тесты и проверка

`mvn clean test`

Модели для проверки взяты из
[`3DModels`](https://github.com/hojik1/CGVSU/tree/main/3DModels):

## Источники
- `ObjReader`: <https://github.com/hojik1/CGVSU/tree/main/Task3/ObjReaderInitial>.
- Модели: <https://github.com/hojik1/CGVSU/tree/main/3DModels>.
