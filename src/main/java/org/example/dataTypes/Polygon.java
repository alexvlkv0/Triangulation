package org.example.dataTypes;

import java.util.ArrayList;
import java.util.Iterator;

public class Polygon {
    public ArrayList<Integer> vertexIndices;
    public ArrayList<Integer> textureVertexIndices;
    public ArrayList<Integer> normalIndices;

    public Polygon(ArrayList<Integer> vertexIndices, ArrayList<Integer> textureVertexIndices, ArrayList<Integer> normalIndices) {
        this.vertexIndices = vertexIndices;
        this.textureVertexIndices = textureVertexIndices;
        this.normalIndices = normalIndices;
    }

    public Polygon(ArrayList<Integer> vertexIndices, ArrayList<Integer> normalIndices) {
        this(vertexIndices, null, normalIndices);
    }

    public Polygon(ArrayList<Integer> vertexIndices) {
        this(vertexIndices, null, null);
    }
}