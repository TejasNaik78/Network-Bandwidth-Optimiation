import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;

/** Compares baseline, failure, and optional restored network capacity. */
public class ReliabilityAnalyzer {

    public int getLinkCount(Graph graph) {
        int count = 0;
        for (int vertex = 0; vertex < graph.vertices; vertex++) {
            for (Edge edge : graph.adjacencyList.get(vertex)) {
                if (edge.capacity > 0) count++;
            }
        }
        return count;
    }

    public void displayLinks(Graph graph) {
        int number = 0;
        System.out.println("Available directed links:");
        for (int vertex = 0; vertex < graph.vertices; vertex++) {
            for (Edge edge : graph.adjacencyList.get(vertex)) {
                if (edge.capacity > 0) {
                    number++;
                    System.out.println(number + ". " + edge.from + " -> "
                            + edge.to + " | " + edge.capacity + " Mbps");
                }
            }
        }
    }

    public void simulateLinkFailures(Graph original, int[] failedLinkNumbers,
            boolean restore) {
        boolean[] failed = new boolean[getLinkCount(original) + 1];
        for (int linkNumber : failedLinkNumbers) {
            failed[linkNumber] = true;
        }
        Graph failureGraph = buildGraph(original, failed, -1);
        String condition = "Failed links: " + join(failedLinkNumbers);
        runScenario(original, failureGraph, "LINK_FAILURE", condition, restore);
    }

    public void simulateRouterFailure(Graph original, int failedRouter,
            boolean restore) {
        Graph failureGraph = buildGraph(original, null, failedRouter);
        String condition = "Failed router: " + failedRouter;
        runScenario(original, failureGraph, "ROUTER_FAILURE", condition, restore);
    }

    private void runScenario(Graph original, Graph failureGraph,
            String type, String condition, boolean restore) {
        RunResult baseline = calculate(original);
        RunResult failed = calculate(failureGraph);
        RunResult restored = restore ? calculate(original) : null;
        boolean agrees = baseline.agrees() && failed.agrees()
                && (!restore || restored.agrees());

        System.out.println("\n========================================");
        System.out.println("         NETWORK RELIABILITY");
        System.out.println("========================================");
        System.out.println("Condition: " + condition);
        printResults("Baseline", baseline, baseline);
        printResults("After failure", failed, baseline);
        if (restore) {
            printResults("After restoration", restored, baseline);
        }
        System.out.println("Algorithm agreement: "
                + (agrees ? "PASSED" : "FAILED"));
        System.out.println("The input network file was not changed.");

        saveResults(type, condition, "Baseline", baseline, baseline);
        saveResults(type, condition, "After failure", failed, baseline);
        if (restore) {
            saveResults(type, condition, "After restoration", restored, baseline);
        }
        System.out.println("========================================");
    }

    private RunResult calculate(Graph graph) {
        EdmondsKarp ek = new EdmondsKarp();
        FordFulkerson ff = new FordFulkerson();
        Dinic dinic = new Dinic();
        int ekFlow = ek.findMaxFlow(copyGraph(graph), false);
        int ffFlow = ff.findMaxFlow(copyGraph(graph), false);
        int dinicFlow = dinic.findMaxFlow(copyGraph(graph), false);
        return new RunResult(ekFlow, ffFlow, dinicFlow,
                ek.getExecutionTimeMs(), ff.getExecutionTimeMs(),
                dinic.getExecutionTimeMs());
    }

    private Graph buildGraph(Graph original, boolean[] failedLinks,
            int failedRouter) {
        Graph result = new Graph(original.vertices);
        result.source = original.source;
        result.destination = original.destination;
        int linkNumber = 0;
        for (int vertex = 0; vertex < original.vertices; vertex++) {
            for (Edge edge : original.adjacencyList.get(vertex)) {
                if (edge.capacity <= 0) continue;
                linkNumber++;
                boolean linkFailed = failedLinks != null
                        && failedLinks[linkNumber];
                boolean routerFailed = failedRouter >= 0
                        && (edge.from == failedRouter || edge.to == failedRouter);
                if (!linkFailed && !routerFailed) {
                    result.addEdge(edge.from, edge.to, edge.capacity);
                }
            }
        }
        return result;
    }

    private Graph copyGraph(Graph original) {
        return buildGraph(original, null, -1);
    }

    private void printResults(String name, RunResult result,
            RunResult baseline) {
        System.out.println("\n" + name + ":");
        System.out.println("Algorithm        Max flow  Flow lost  Retained");
        printAlgorithm("Edmonds-Karp", result.ekFlow, baseline.ekFlow);
        printAlgorithm("Ford-Fulkerson", result.ffFlow, baseline.ffFlow);
        printAlgorithm("Dinic", result.dinicFlow, baseline.dinicFlow);
    }

    private void printAlgorithm(String name, int flow, int baselineFlow) {
        int lost = baselineFlow - flow;
        double retained = baselineFlow == 0 ? 100.0
                : flow * 100.0 / baselineFlow;
        System.out.printf("%-16s %-9d %-10d %.2f%%%n",
                name, flow, lost, retained);
    }

    private void saveResults(String type, String condition, String stage,
            RunResult result, RunResult baseline) {
        Path path = Paths.get("../output/reliability_results.csv");
        try {
            if (path.getParent() != null) Files.createDirectories(path.getParent());
            boolean header = !Files.exists(path) || Files.size(path) == 0;
            try (BufferedWriter writer = Files.newBufferedWriter(path,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
                if (header) {
                    writer.write("ScenarioType,Condition,Stage,Algorithm,"
                            + "MaximumFlowMbps,FlowLostMbps,RetainedPercent,ExecutionTimeMs");
                    writer.newLine();
                }
                String[] names = {"Edmonds-Karp", "Ford-Fulkerson", "Dinic"};
                int[] flows = {result.ekFlow, result.ffFlow, result.dinicFlow};
                double[] times = {result.ekTime, result.ffTime, result.dinicTime};
                int[] baselineFlows = {baseline.ekFlow, baseline.ffFlow,
                    baseline.dinicFlow};
                for (int i = 0; i < names.length; i++) {
                    double retained = baselineFlows[i] == 0 ? 100.0
                            : flows[i] * 100.0 / baselineFlows[i];
                    writer.write(type + ",\"" + condition + "\"," + stage
                            + "," + names[i] + "," + flows[i] + ","
                            + (baselineFlows[i] - flows[i]) + "," + retained
                            + "," + times[i]);
                    writer.newLine();
                }
            }
            System.out.println("Reliability results appended to "
                    + path.toAbsolutePath());
        } catch (IOException e) {
            System.out.println("Could not save reliability results: "
                    + e.getMessage());
        }
    }

    private String join(int[] values) {
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            if (i > 0) result.append("; ");
            result.append(values[i]);
        }
        return result.toString();
    }

    private static class RunResult {
        private final int ekFlow;
        private final int ffFlow;
        private final int dinicFlow;
        private final double ekTime;
        private final double ffTime;
        private final double dinicTime;

        RunResult(int ekFlow, int ffFlow, int dinicFlow,
                double ekTime, double ffTime, double dinicTime) {
            this.ekFlow = ekFlow;
            this.ffFlow = ffFlow;
            this.dinicFlow = dinicFlow;
            this.ekTime = ekTime;
            this.ffTime = ffTime;
            this.dinicTime = dinicTime;
        }

        boolean agrees() {
            return ekFlow == ffFlow && ekFlow == dinicFlow;
        }
    }
}
