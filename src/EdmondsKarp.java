
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;

public class EdmondsKarp {

    private int augmentations;
    private long bfsEdgeScans;
    private double executionTimeMs;

    public int getAugmentations() {
        return augmentations;
    }

    public long getBfsEdgeScans() {
        return bfsEdgeScans;
    }

    public double getExecutionTimeMs() {
        return executionTimeMs;
    }

    // Preserves compatibility with existing Main.java.
    public int findMaxFlow(Graph graph) {
        return findMaxFlow(graph, true);
    }

    // verbose=false suppresses path-by-path output during benchmarking.
    public int findMaxFlow(Graph graph, boolean verbose) {

        augmentations = 0;
        bfsEdgeScans = 0;
        executionTimeMs = 0;

        int source = graph.source;
        int destination = graph.destination;
        int maxFlow = 0;

        long startTime = System.nanoTime();

        while (true) {

            Edge[] parent = new Edge[graph.vertices];

            if (!bfs(graph, source, destination, parent)) {
                break;
            }

            int bottleneck = Integer.MAX_VALUE;

            // Find the bottleneck capacity.
            for (int current = destination;
                    current != source;
                    current = parent[current].from) {

                bottleneck = Math.min(
                        bottleneck,
                        parent[current].getResidualCapacity());
            }

            // Update flow and reverse residual edges.
            List<Edge> path = new ArrayList<>();

            for (int current = destination;
                    current != source; ) {

                Edge edge = parent[current];
                path.add(edge);

                edge.flow += bottleneck;
                edge.reverse.flow -= bottleneck;

                current = edge.from;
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
            System.out.println("         EDMONDS-KARP RESULT");
            System.out.println("========================================");
            System.out.println("Maximum Flow     : " + maxFlow + " Mbps");
            System.out.println("Augmentations    : " + augmentations);
            System.out.printf(
                    "Execution Time   : %.4f ms%n", executionTimeMs);
            System.out.println("========================================");
        }

        return maxFlow;
    }

    private boolean bfs(
            Graph graph,
            int source,
            int destination,
            Edge[] parent) {

        boolean[] visited = new boolean[graph.vertices];
        Queue<Integer> queue = new ArrayDeque<>();

        queue.add(source);
        visited[source] = true;

        while (!queue.isEmpty()) {

            int current = queue.poll();

            for (Edge edge : graph.adjacencyList.get(current)) {
                bfsEdgeScans++;

                if (!visited[edge.to]
                        && edge.getResidualCapacity() > 0) {

                    parent[edge.to] = edge;
                    visited[edge.to] = true;

                    if (edge.to == destination) {
                        return true;
                    }

                    queue.add(edge.to);
                }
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

        // Path was reconstructed from destination to source.
        for (int i = path.size() - 1; i >= 0; i--) {
            System.out.print(" -> " + path.get(i).to);
        }

        System.out.println();
        System.out.println("Bottleneck: " + bottleneck + " Mbps");
        System.out.println("Current Flow: " + currentFlow + " Mbps");
    }
}
