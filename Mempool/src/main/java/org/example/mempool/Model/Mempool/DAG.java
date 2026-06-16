package org.example.mempool.Model.Mempool;

import java.util.*;

public class DAG {
    private Map<String, List<String>> adjacencyList;
    private Map<String, List<String>> reverseAdjacencyList;
    private Set<String> vertices;

    public DAG() {
        adjacencyList = new HashMap<>();
        reverseAdjacencyList = new HashMap<>();
        vertices = new HashSet<>();
    }

    public void addVertex(String txid) {
        vertices.add(txid);
        adjacencyList.putIfAbsent(txid, new ArrayList<>());
        reverseAdjacencyList.putIfAbsent(txid, new ArrayList<>());
    }

    public boolean addEdge(String parent, String child) {
        if (!vertices.contains(parent) || !vertices.contains(child)) {
            return false;
        }

        if (wouldCreateCycle(parent, child)) {
            return false;
        }

        adjacencyList.get(parent).add(child);
        reverseAdjacencyList.get(child).add(parent);
        return true;
    }

    private boolean wouldCreateCycle(String start, String target) {
        Set<String> visited = new HashSet<>();
        Queue<String> queue = new LinkedList<>();
        queue.add(target);

        while (!queue.isEmpty()) {
            String current = queue.poll();
            if (current.equals(start)) {
                return true;
            }
            if (visited.add(current)) {
                queue.addAll(adjacencyList.getOrDefault(current, new ArrayList<>()));
            }
        }
        return false;
    }

    public void removeVertex(String txid) {
        vertices.remove(txid);

        for (String parent : reverseAdjacencyList.getOrDefault(txid, new ArrayList<>())) {
            adjacencyList.get(parent).remove(txid);
        }

        for (String child : adjacencyList.getOrDefault(txid, new ArrayList<>())) {
            reverseAdjacencyList.get(child).remove(txid);
        }

        adjacencyList.remove(txid);
        reverseAdjacencyList.remove(txid);
    }

    public List<String> topologicalSort() {
        List<String> result = new ArrayList<>();
        Map<String, Integer> inDegree = new HashMap<>();
        Queue<String> queue = new LinkedList<>();

        for (String vertex : vertices) {
            inDegree.put(vertex, reverseAdjacencyList.getOrDefault(vertex, new ArrayList<>()).size());
            if (inDegree.get(vertex) == 0) {
                queue.add(vertex);
            }
        }

        while (!queue.isEmpty()) {
            String vertex = queue.poll();
            result.add(vertex);

            for (String neighbor : adjacencyList.getOrDefault(vertex, new ArrayList<>())) {
                inDegree.put(neighbor, inDegree.get(neighbor) - 1);
                if (inDegree.get(neighbor) == 0) {
                    queue.add(neighbor);
                }
            }
        }

        if (result.size() != vertices.size()) {
            throw new IllegalStateException("DAG contains a cycle!");
        }

        return result;
    }

    public Set<String> getAncestors(String txid) {
        Set<String> ancestors = new HashSet<>();
        Queue<String> queue = new LinkedList<>(reverseAdjacencyList.getOrDefault(txid, new ArrayList<>()));

        while (!queue.isEmpty()) {
            String ancestor = queue.poll();
            if (ancestors.add(ancestor)) {
                queue.addAll(reverseAdjacencyList.getOrDefault(ancestor, new ArrayList<>()));
            }
        }
        return ancestors;
    }

    public Set<String> getDescendants(String txid) {
        Set<String> descendants = new HashSet<>();
        Queue<String> queue = new LinkedList<>(adjacencyList.getOrDefault(txid, new ArrayList<>()));

        while (!queue.isEmpty()) {
            String descendant = queue.poll();
            if (descendants.add(descendant)) {
                queue.addAll(adjacencyList.getOrDefault(descendant, new ArrayList<>()));
            }
        }
        return descendants;
    }

    public boolean hasCycle() {
        try {
            topologicalSort();
            return false;
        } catch (IllegalStateException e) {
            return true;
        }
    }

    public List<String> getParents(String txid) {
        return new ArrayList<>(reverseAdjacencyList.getOrDefault(txid, new ArrayList<>()));
    }

    public List<String> getChildren(String txid) {
        return new ArrayList<>(adjacencyList.getOrDefault(txid, new ArrayList<>()));
    }

    public boolean containsVertex(String txid) {
        return vertices.contains(txid);
    }

    public int getVertexCount() {
        return vertices.size();
    }

    public Set<String> getVertices() {
        return new HashSet<>(vertices);
    }
}