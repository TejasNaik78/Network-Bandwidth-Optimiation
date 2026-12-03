import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;

/** Finds minimum-cut links and creates a separate graph for an upgrade test. */
public class CapacityUpgradeSimulator {

    public List<Edge> findMinimumCutEdges(Graph graph) {
        boolean[] reachable = new boolean[graph.vertices];
        Queue<Integer> queue = new ArrayDeque<>();
        reachable[graph.source] = true;
        queue.add(graph.source);

        while (!queue.isEmpty()) {
            int current = queue.remove();
            for (Edge edge : graph.adjacencyList.get(current)) {
                if (!reachable[edge.to]
                        && edge.getResidualCapacity() > 0) {
                    reachable[edge.to] = true;
                    queue.add(edge.to);
                }
            }
        }

        List<Edge> cutEdges = new ArrayList<>();
        for (int vertex = 0; vertex < graph.vertices; vertex++) {
            for (Edge edge : graph.adjacencyList.get(vertex)) {
                if (edge.capacity > 0 && reachable[edge.from]
                        && !reachable[edge.to]) {
                    cutEdges.add(edge);
                }
            }
        }
        return cutEdges;
    }

    public Graph createUpgradedCopy(Graph original, int edgeFrom,
            int edgeTo, int newCapacity) {
        Graph upgraded = new Graph(original.vertices);
        upgraded.source = original.source;
        upgraded.destination = original.destination;
        boolean found = false;

        for (int vertex = 0; vertex < original.vertices; vertex++) {
            for (Edge edge : original.adjacencyList.get(vertex)) {
                if (edge.capacity > 0) {
                    int capacity = edge.capacity;
                    if (edge.from == edgeFrom && edge.to == edgeTo) {
                        capacity = newCapacity;
                        found = true;
                    }
                    upgraded.addEdge(edge.from, edge.to, capacity);
                }
            }
        }

        if (!found) {
            throw new IllegalArgumentException("Selected link was not found.");
        }
        return upgraded;
    }
}
