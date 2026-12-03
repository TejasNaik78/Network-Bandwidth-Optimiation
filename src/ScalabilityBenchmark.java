import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;

/** Benchmarks the three algorithms over several generated network sizes. */
public class ScalabilityBenchmark {

    public void run(int[] vertexCounts, int[] edgeCounts,
            int maxCapacity, int trials) {
        System.out.println("\n========================================");
        System.out.println("       SCALABILITY BENCHMARK");
        System.out.println("========================================");
        System.out.println("Measured trials per size: " + trials);
        System.out.println("Each algorithm uses the same generated topology per size.");

        for (int size = 0; size < vertexCounts.length; size++) {
            benchmarkSize(vertexCounts[size], edgeCounts[size],
                    maxCapacity, trials);
        }
        System.out.println("========================================");
    }

    private void benchmarkSize(int vertices, int edges,
            int maxCapacity, int trials) {
        Path networkFile = null;
        try {
            networkFile = Files.createTempFile("network-scalability-", ".txt");
            System.out.println("\nGenerating network: " + vertices
                    + " vertices, " + edges + " edges...");
            NetworkGenerator.generate(networkFile.toString(),
                    vertices, edges, maxCapacity);
            Graph template = NetworkReader.readNetwork(networkFile.toString());
            if (template == null) {
                System.out.println("Skipping this network size.");
                return;
            }

            // Warm-up runs are excluded from the measured trials.
            new EdmondsKarp().findMaxFlow(copyGraph(template), false);
            new FordFulkerson().findMaxFlow(copyGraph(template), false);
            new Dinic().findMaxFlow(copyGraph(template), false);

            double[][] times = new double[3][trials];
            double[] iterations = new double[3];
            double[] bfsScans = new double[3];
            double[] dfsScans = new double[3];
            int[] flows = new int[3];
            int expectedFlow = -1;
            boolean flowsAgree = true;

            for (int trial = 0; trial < trials; trial++) {
                Graph ekGraph = copyGraph(template);
                Graph ffGraph = copyGraph(template);
                Graph dinicGraph = copyGraph(template);
                EdmondsKarp ek = new EdmondsKarp();
                FordFulkerson ff = new FordFulkerson();
                Dinic dinic = new Dinic();
                int flowEK;
                int flowFF;
                int flowDinic;

                // Rotate execution order to reduce consistent order bias.
                if (trial % 3 == 0) {
                    flowEK = ek.findMaxFlow(ekGraph, false);
                    flowFF = ff.findMaxFlow(ffGraph, false);
                    flowDinic = dinic.findMaxFlow(dinicGraph, false);
                } else if (trial % 3 == 1) {
                    flowFF = ff.findMaxFlow(ffGraph, false);
                    flowDinic = dinic.findMaxFlow(dinicGraph, false);
                    flowEK = ek.findMaxFlow(ekGraph, false);
                } else {
                    flowDinic = dinic.findMaxFlow(dinicGraph, false);
                    flowEK = ek.findMaxFlow(ekGraph, false);
                    flowFF = ff.findMaxFlow(ffGraph, false);
                }

                times[0][trial] = ek.getExecutionTimeMs();
                times[1][trial] = ff.getExecutionTimeMs();
                times[2][trial] = dinic.getExecutionTimeMs();
                iterations[0] += ek.getAugmentations();
                iterations[1] += ff.getAugmentations();
                iterations[2] += dinic.getPhases();
                bfsScans[0] += ek.getBfsEdgeScans();
                bfsScans[2] += dinic.getBfsEdgeScans();
                dfsScans[1] += ff.getDfsEdgeScans();
                dfsScans[2] += dinic.getDfsOperations();
                flows[0] = flowEK;
                flows[1] = flowFF;
                flows[2] = flowDinic;

                if (expectedFlow < 0) {
                    expectedFlow = flowEK;
                }
                if (flowEK != flowFF || flowEK != flowDinic
                        || flowEK != expectedFlow) {
                    flowsAgree = false;
                }
            }

            printResults(vertices, edges, trials, flows,
                    flowsAgree, times, iterations, bfsScans, dfsScans);
            saveResults(vertices, edges, trials, flows,
                    flowsAgree, times, iterations, bfsScans, dfsScans);
        } catch (IOException e) {
            System.out.println("Could not run this network size: "
                    + e.getMessage());
        } finally {
            if (networkFile != null) {
                try {
                    Files.deleteIfExists(networkFile);
                } catch (IOException e) {
                    System.out.println("Could not remove temporary network: "
                            + e.getMessage());
                }
            }
        }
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

    private void printResults(int vertices, int edges, int trials,
            int[] flows, boolean flowsAgree, double[][] times,
            double[] iterations, double[] bfsScans, double[] dfsScans) {
        System.out.println("\nResults for " + vertices + " vertices / "
                + edges + " edges (" + trials + " trials)");
        System.out.println("Metric                         Edmonds-Karp  Ford-Fulkerson  Dinic");
        System.out.printf("Maximum flow (Mbps)            %-14d %-15d %d%n",
                flows[0], flows[1], flows[2]);
        System.out.printf("Average time (ms)              %-14.4f %-15.4f %.4f%n",
                average(times[0]), average(times[1]), average(times[2]));
        System.out.printf("Minimum time (ms)              %-14.4f %-15.4f %.4f%n",
                minimum(times[0]), minimum(times[1]), minimum(times[2]));
        System.out.printf("Maximum time (ms)              %-14.4f %-15.4f %.4f%n",
                maximum(times[0]), maximum(times[1]), maximum(times[2]));
        System.out.printf("Average iterations/phases      %-14.2f %-15.2f %.2f%n",
                iterations[0] / trials, iterations[1] / trials,
                iterations[2] / trials);
        System.out.printf("Average BFS edge scans         %-14.2f %-15.2f %.2f%n",
                bfsScans[0] / trials, bfsScans[1] / trials,
                bfsScans[2] / trials);
        System.out.printf("Average DFS operations         %-14.2f %-15.2f %.2f%n",
                dfsScans[0] / trials, dfsScans[1] / trials,
                dfsScans[2] / trials);
        System.out.printf("Speedup vs Edmonds-Karp        %-14s %-15s %s%n",
                "baseline", percentSpeedup(average(times[0]), average(times[1])),
                percentSpeedup(average(times[0]), average(times[2])));
        System.out.println("Flow verification: "
                + (flowsAgree ? "PASSED - all algorithms agree."
                        : "FAILED - flow results differ."));
    }

    private void saveResults(int vertices, int edges, int trials, int[] flows,
            boolean flowsAgree, double[][] times, double[] iterations,
            double[] bfsScans, double[] dfsScans) {
        Path path = Paths.get("../output/scalability_benchmark_results.csv");
        try {
            if (path.getParent() != null) {
                Files.createDirectories(path.getParent());
            }
            boolean writeHeader = !Files.exists(path) || Files.size(path) == 0;
            try (BufferedWriter writer = Files.newBufferedWriter(path,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
                if (writeHeader) {
                    writer.write("Vertices,Edges,Trials,Algorithm,MaximumFlowMbps,"
                            + "FlowAgreement,AverageIterations,AverageTimeMs,"
                            + "MinimumTimeMs,MaximumTimeMs,AverageBFSEdgeScans,"
                            + "AverageDFSEdgeScans,SpeedupVsEdmondsKarpPercent");
                    writer.newLine();
                }
                String[] algorithms = {"Edmonds-Karp", "Ford-Fulkerson", "Dinic"};
                for (int i = 0; i < algorithms.length; i++) {
                    writer.write(vertices + "," + edges + "," + trials + ","
                            + algorithms[i] + "," + flows[i] + "," + flowsAgree
                            + "," + (iterations[i] / trials) + ","
                            + average(times[i]) + "," + minimum(times[i]) + ","
                            + maximum(times[i]) + "," + (bfsScans[i] / trials)
                            + "," + (dfsScans[i] / trials) + ","
                            + (i == 0 ? 0.0 : speedupPercent(
                                    average(times[0]), average(times[i]))));
                    writer.newLine();
                }
            }
            System.out.println("Scalability results appended to "
                    + path.toAbsolutePath());
        } catch (IOException e) {
            System.out.println("Could not save scalability results: "
                    + e.getMessage());
        }
    }

    private double average(double[] values) {
        double total = 0;
        for (double value : values) total += value;
        return total / values.length;
    }

    private double minimum(double[] values) {
        double result = Double.POSITIVE_INFINITY;
        for (double value : values) result = Math.min(result, value);
        return result;
    }

    private double maximum(double[] values) {
        double result = Double.NEGATIVE_INFINITY;
        for (double value : values) result = Math.max(result, value);
        return result;
    }

    private String percentSpeedup(double baseline, double comparison) {
        return baseline == 0 ? "n/a"
                : String.format("%.2f%%", speedupPercent(baseline, comparison));
    }

    private double speedupPercent(double baseline, double comparison) {
        return baseline == 0 ? 0 : ((baseline - comparison) / baseline) * 100.0;
    }
}
