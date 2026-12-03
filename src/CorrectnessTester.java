import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Queue;

/** Runs built-in maximum-flow and input-validation correctness checks. */
public class CorrectnessTester {

    private int passed;
    private int failed;

    public boolean runAll() {
        passed = 0;
        failed = 0;

        System.out.println("\n========================================");
        System.out.println("       AUTOMATIC CORRECTNESS TESTS");
        System.out.println("========================================");
        System.out.println("Checks: known maximum flow, agreement of all algorithms,"
                + " and max-flow/min-cut equality.");

        testNetwork("Single path", 4, 0, 3, 5,
                new int[][] {{0, 1, 8}, {1, 2, 6}, {2, 3, 5}});
        testNetwork("Multiple paths", 4, 0, 3, 5,
                new int[][] {{0, 1, 3}, {0, 2, 2}, {1, 2, 1},
                    {1, 3, 2}, {2, 3, 4}});
        testNetwork("No source-to-destination path", 4, 0, 3, 0,
                new int[][] {{0, 1, 7}, {2, 3, 9}});
        testNetwork("Disconnected vertices", 6, 0, 5, 4,
                new int[][] {{0, 1, 4}, {1, 5, 4}, {2, 3, 8}});
        testNetwork("Reverse residual rerouting", 6, 0, 5, 23,
                new int[][] {{0, 1, 16}, {0, 2, 13}, {1, 2, 10},
                    {2, 1, 4}, {1, 3, 12}, {3, 2, 9}, {2, 4, 14},
                    {4, 3, 7}, {3, 5, 20}, {4, 5, 4}});
        testInvalidInput();

        System.out.println("\n========================================");
        System.out.println("Tests passed: " + passed);
        System.out.println("Tests failed: " + failed);
        System.out.println("Overall result: " + (failed == 0 ? "PASSED" : "FAILED"));
        System.out.println("========================================");
        return failed == 0;
    }

    private void testNetwork(String name, int vertices, int source,
            int destination, int expectedFlow, int[][] edges) {
        Graph base = createGraph(vertices, source, destination, edges);
        Graph ekGraph = copyGraph(base);
        Graph ffGraph = copyGraph(base);
        Graph dinicGraph = copyGraph(base);

        int ekFlow = new EdmondsKarp().findMaxFlow(ekGraph, false);
        int ffFlow = new FordFulkerson().findMaxFlow(ffGraph, false);
        int dinicFlow = new Dinic().findMaxFlow(dinicGraph, false);
        int ekCut = minimumCutCapacity(ekGraph);
        int ffCut = minimumCutCapacity(ffGraph);
        int dinicCut = minimumCutCapacity(dinicGraph);

        boolean valid = ekFlow == expectedFlow
                && ffFlow == expectedFlow
                && dinicFlow == expectedFlow
                && ekCut == ekFlow
                && ffCut == ffFlow
                && dinicCut == dinicFlow;

        report(name, valid,
                "expected flow=" + expectedFlow
                + "; EK=" + ekFlow + "/cut " + ekCut
                + "; FF=" + ffFlow + "/cut " + ffCut
                + "; Dinic=" + dinicFlow + "/cut " + dinicCut);
    }

    private void testInvalidInput() {
        Path inputFile = null;
        try {
            inputFile = Files.createTempFile("network-invalid-test", ".txt");
            Files.writeString(inputFile, "2 1\n0 1\n0 1 0\n");
            boolean rejected = NetworkReader.readNetwork(inputFile.toString()) == null;
            report("Invalid capacity is rejected", rejected,
                    rejected ? "zero-capacity edge rejected as expected"
                            : "reader accepted a zero-capacity edge");
        } catch (IOException e) {
            report("Invalid input test", false,
                    "could not create temporary input: " + e.getMessage());
        } finally {
            if (inputFile != null) {
                try {
                    Files.deleteIfExists(inputFile);
                } catch (IOException e) {
                    System.out.println("Could not remove temporary test file: "
                            + e.getMessage());
                }
            }
        }
    }

    private Graph createGraph(int vertices, int source,
            int destination, int[][] edges) {
        Graph graph = new Graph(vertices);
        graph.source = source;
        graph.destination = destination;
        for (int[] edge : edges) {
            graph.addEdge(edge[0], edge[1], edge[2]);
        }
        return graph;
    }

    private Graph copyGraph(Graph original) {
        Graph copy = new Graph(original.vertices);
        copy.source = original.source;
        copy.destination = original.destination;
        for (int vertex = 0; vertex < original.vertices; vertex++) {
            for (Edge edge : original.adjacencyList.get(vertex)) {
                if (edge.capacity > 0) {
                    copy.addEdge(edge.from, edge.to, edge.capacity);
                }
            }
        }
        return copy;
    }

    private int minimumCutCapacity(Graph graph) {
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

        int capacity = 0;
        for (int vertex = 0; vertex < graph.vertices; vertex++) {
            for (Edge edge : graph.adjacencyList.get(vertex)) {
                if (edge.capacity > 0 && reachable[edge.from]
                        && !reachable[edge.to]) {
                    capacity += edge.capacity;
                }
            }
        }
        return capacity;
    }

    private void report(String name, boolean success, String details) {
        if (success) {
            passed++;
        } else {
            failed++;
        }
        System.out.println((success ? "[PASS] " : "[FAIL] ")
                + name + " - " + details);
    }
}
