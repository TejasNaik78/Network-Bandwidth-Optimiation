import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Queue;

/** Dinic's maximum-flow algorithm using the project's residual Edge objects. */
public class Dinic {

    private int phases;
    private long bfsEdgeScans;
    private long dfsOperations;
    private double executionTimeMs;

    public int getPhases() {
        return phases;
    }

    public long getDfsOperations() {
        return dfsOperations;
    }

    public long getBfsEdgeScans() {
        return bfsEdgeScans;
    }

    public double getExecutionTimeMs() {
        return executionTimeMs;
    }

    public int findMaxFlow(Graph graph) {
        return findMaxFlow(graph, true);
    }

    /** Set verbose=false to suppress phase output during benchmarking. */
    public int findMaxFlow(Graph graph, boolean verbose) {
        phases = 0;
        bfsEdgeScans = 0;
        dfsOperations = 0;
        executionTimeMs = 0;

        int source = graph.source;
        int destination = graph.destination;
        int maxFlow = 0;
        int[] level = new int[graph.vertices];
        int[] nextEdge = new int[graph.vertices];
        long startTime = System.nanoTime();

        while (buildLevelGraph(graph, source, destination, level)) {
            phases++;
            Arrays.fill(nextEdge, 0);
            int pushed;
            while ((pushed = sendFlow(graph, source, destination,
                    Integer.MAX_VALUE, level, nextEdge)) > 0) {
                maxFlow += pushed;
            }
            if (verbose) {
                System.out.println("Dinic phase " + phases
                        + " completed. Current Flow: " + maxFlow + " Mbps");
            }
        }

        executionTimeMs = (System.nanoTime() - startTime) / 1_000_000.0;
        if (verbose) {
            System.out.println("\n========================================");
            System.out.println("             DINIC RESULT");
            System.out.println("========================================");
            System.out.println("Maximum Flow     : " + maxFlow + " Mbps");
            System.out.println("BFS Phases       : " + phases);
            System.out.println("DFS Operations   : " + dfsOperations);
            System.out.printf("Execution Time   : %.4f ms%n", executionTimeMs);
            System.out.println("========================================");
        }
        return maxFlow;
    }

    private boolean buildLevelGraph(Graph graph, int source,
            int destination, int[] level) {
        Arrays.fill(level, -1);
        Queue<Integer> queue = new ArrayDeque<>();
        level[source] = 0;
        queue.add(source);

        while (!queue.isEmpty()) {
            int current = queue.remove();
            for (Edge edge : graph.adjacencyList.get(current)) {
                bfsEdgeScans++;
                if (edge.getResidualCapacity() > 0 && level[edge.to] < 0) {
                    level[edge.to] = level[current] + 1;
                    queue.add(edge.to);
                }
            }
        }
        return level[destination] >= 0;
    }

    private int sendFlow(Graph graph, int current, int destination,
            int available, int[] level, int[] nextEdge) {
        dfsOperations++;
        if (current == destination) {
            return available;
        }

        while (nextEdge[current] < graph.adjacencyList.get(current).size()) {
            Edge edge = graph.adjacencyList.get(current)
                    .get(nextEdge[current]);
            if (edge.getResidualCapacity() > 0
                    && level[edge.to] == level[current] + 1) {
                int pushed = sendFlow(graph, edge.to, destination,
                        Math.min(available, edge.getResidualCapacity()),
                        level, nextEdge);
                if (pushed > 0) {
                    edge.flow += pushed;
                    edge.reverse.flow -= pushed;
                    return pushed;
                }
            }
            nextEdge[current]++;
        }
        return 0;
    }
}
