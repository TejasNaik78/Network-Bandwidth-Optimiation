
import java.util.ArrayDeque;
import java.util.ArrayList;
// import java.util.Arrays;
import java.util.Deque;
import java.util.List;

public class FordFulkerson {

    private int augmentations;
    private long dfsEdgeScans;
    private double executionTimeMs;

    public int getAugmentations() {
        return augmentations;
    }

    public long getDfsEdgeScans() {
        return dfsEdgeScans;
    }

    public double getExecutionTimeMs() {
        return executionTimeMs;
    }

    // Existing method: keeps compatibility with Main.java.
    public int findMaxFlow(Graph graph) {
        return findMaxFlow(graph, true);
    }

    // Set verbose=false for performance benchmarking.
    public int findMaxFlow(Graph graph, boolean verbose) {

        augmentations = 0;
        dfsEdgeScans = 0;
        executionTimeMs = 0;

        int source = graph.source;
        int destination = graph.destination;
        int maxFlow = 0;

        long startTime = System.nanoTime();

        while (true) {

            Edge[] parentEdge = new Edge[graph.vertices];

            if (!findPath(graph, source, destination, parentEdge)) {
                break;
            }

            List<Edge> path = new ArrayList<>();
            int bottleneck = Integer.MAX_VALUE;

            // Reconstruct the path and find its bottleneck.
            for (int v = destination; v != source; ) {
                Edge edge = parentEdge[v];
                path.add(edge);
                bottleneck = Math.min(
                        bottleneck, edge.getResidualCapacity());
                v = edge.from;
            }

            // Update forward and reverse residual flows.
            for (Edge edge : path) {
                edge.flow += bottleneck;
                edge.reverse.flow -= bottleneck;
            }

            maxFlow += bottleneck;
            augmentations++;

            if (verbose) {
                printAugmentation(
                        source, path, bottleneck, maxFlow);
            }
        }

        executionTimeMs =
                (System.nanoTime() - startTime) / 1_000_000.0;

        if (verbose) {
            System.out.println("\n========================================");
            System.out.println("       FORD-FULKERSON RESULT");
            System.out.println("========================================");
            System.out.println("Maximum Flow     : " + maxFlow + " Mbps");
            System.out.println("Augmentations    : " + augmentations);
            System.out.printf(
                    "Execution Time   : %.4f ms%n", executionTimeMs);
            System.out.println("========================================");
        }

        return maxFlow;
    }

    // Iterative DFS avoids recursive stack overflow on deep graphs.
    private boolean findPath(
            Graph graph,
            int source,
            int destination,
            Edge[] parentEdge) {

        boolean[] visited = new boolean[graph.vertices];

        // Tracks the next outgoing edge to examine at each vertex.
        int[] nextEdgeIndex = new int[graph.vertices];

        Deque<Integer> stack = new ArrayDeque<>();

        visited[source] = true;
        stack.push(source);

        while (!stack.isEmpty()) {

            int current = stack.peek();

            if (current == destination) {
                return true;
            }

            List<Edge> edges = graph.adjacencyList.get(current);
            boolean advanced = false;

            while (nextEdgeIndex[current] < edges.size()) {

                Edge edge = edges.get(nextEdgeIndex[current]++);
                dfsEdgeScans++;

                if (!visited[edge.to]
                        && edge.getResidualCapacity() > 0) {

                    visited[edge.to] = true;
                    parentEdge[edge.to] = edge;
                    stack.push(edge.to);
                    advanced = true;
                    break;
                }
            }

            if (!advanced) {
                stack.pop();
            }
        }

        return false;
    }

    private void printAugmentation(
            int source,
            List<Edge> path,
            int bottleneck,
            int currentFlow) {

        System.out.println("\nAugmentation " + augmentations);
        System.out.print("Path: " + source);

        // The reconstructed path is in reverse order.
        for (int i = path.size() - 1; i >= 0; i--) {
            System.out.print(" -> " + path.get(i).to);
        }

        System.out.println();
        System.out.println("Bottleneck: " + bottleneck + " Mbps");
        System.out.println("Current Flow: " + currentFlow + " Mbps");
    }
}
