import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;

/** Applies whole-network capacity restrictions to simulated traffic cases. */
public class CongestionSimulator {

    public void run(Graph original, int moderateReduction,
            int heavyReduction) {
        int[] reductions = {0, moderateReduction, heavyReduction};
        String[] scenarioNames = {"Normal", "Moderate congestion", "Heavy congestion"};
        int edgeCount = countOriginalEdges(original);
        int baselineFlow = -1;
        boolean allScenariosAgree = true;

        System.out.println("\n========================================");
        System.out.println("         CONGESTION SIMULATION");
        System.out.println("========================================");
        System.out.println("Each link's usable capacity is reduced by the selected percentage.");
        System.out.println("Capacities are scaled down using whole Mbps values.");

        for (int scenario = 0; scenario < reductions.length; scenario++) {
            Graph baseScenario = makeScenario(original, reductions[scenario]);
            ScenarioResult ek = runEdmondsKarp(baseScenario);
            ScenarioResult ff = runFordFulkerson(baseScenario);
            ScenarioResult dinic = runDinic(baseScenario);
            boolean agrees = ek.flow == ff.flow && ek.flow == dinic.flow;
            if (!agrees) {
                allScenariosAgree = false;
            }
            if (scenario == 0) {
                baselineFlow = dinic.flow;
            }

            System.out.println("\n" + scenarioNames[scenario]
                    + " (capacity reduction: " + reductions[scenario] + "%)");
            System.out.println("Metric                    Edmonds-Karp  Ford-Fulkerson  Dinic");
            System.out.printf("Maximum flow (Mbps)       %-14d %-15d %d%n",
                    ek.flow, ff.flow, dinic.flow);
            System.out.printf("Flow reduction (Mbps)     %-14d %-15d %d%n",
                    baselineFlow - ek.flow, baselineFlow - ff.flow,
                    baselineFlow - dinic.flow);
            System.out.printf("Execution time (ms)       %-14.4f %-15.4f %.4f%n",
                    ek.timeMs, ff.timeMs, dinic.timeMs);
            System.out.printf("Iterations / phases       %-14d %-15d %d%n",
                    ek.iterations, ff.iterations, dinic.iterations);
            System.out.println("Algorithm agreement: "
                    + (agrees ? "PASSED" : "FAILED"));

            saveScenario(scenarioNames[scenario], reductions[scenario],
                    original.vertices, edgeCount, ek, ff, dinic);
        }

        System.out.println("\nOverall flow verification: "
                + (allScenariosAgree ? "PASSED" : "FAILED"));
        System.out.println("No changes were written to the input network.");
        System.out.println("========================================");
    }

    private ScenarioResult runEdmondsKarp(Graph scenario) {
        EdmondsKarp algorithm = new EdmondsKarp();
        int flow = algorithm.findMaxFlow(copyGraph(scenario), false);
        return new ScenarioResult(flow, algorithm.getExecutionTimeMs(),
                algorithm.getAugmentations(), algorithm.getBfsEdgeScans(), 0);
    }

    private ScenarioResult runFordFulkerson(Graph scenario) {
        FordFulkerson algorithm = new FordFulkerson();
        int flow = algorithm.findMaxFlow(copyGraph(scenario), false);
        return new ScenarioResult(flow, algorithm.getExecutionTimeMs(),
                algorithm.getAugmentations(), 0, algorithm.getDfsEdgeScans());
    }

    private ScenarioResult runDinic(Graph scenario) {
        Dinic algorithm = new Dinic();
        int flow = algorithm.findMaxFlow(copyGraph(scenario), false);
        return new ScenarioResult(flow, algorithm.getExecutionTimeMs(),
                algorithm.getPhases(), algorithm.getBfsEdgeScans(),
                algorithm.getDfsOperations());
    }

    private Graph makeScenario(Graph original, int reductionPercent) {
        Graph scenario = new Graph(original.vertices);
        scenario.source = original.source;
        scenario.destination = original.destination;
        for (int vertex = 0; vertex < original.vertices; vertex++) {
            for (Edge edge : original.adjacencyList.get(vertex)) {
                if (edge.capacity > 0) {
                    long scaled = (long) edge.capacity
                            * (100 - reductionPercent) / 100;
                    scenario.addEdge(edge.from, edge.to, (int) scaled);
                }
            }
        }
        return scenario;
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

    private int countOriginalEdges(Graph graph) {
        int count = 0;
        for (int vertex = 0; vertex < graph.vertices; vertex++) {
            for (Edge edge : graph.adjacencyList.get(vertex)) {
                if (edge.capacity > 0) count++;
            }
        }
        return count;
    }

    private void saveScenario(String name, int reductionPercent,
            int vertices, int edges, ScenarioResult ek,
            ScenarioResult ff, ScenarioResult dinic) {
        Path path = Paths.get("../output/congestion_scenario_results.csv");
        try {
            if (path.getParent() != null) {
                Files.createDirectories(path.getParent());
            }
            boolean writeHeader = !Files.exists(path) || Files.size(path) == 0;
            try (BufferedWriter writer = Files.newBufferedWriter(path,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
                if (writeHeader) {
                    writer.write("Scenario,CapacityReductionPercent,Vertices,Edges,"
                            + "Algorithm,MaximumFlowMbps,ExecutionTimeMs,"
                            + "Iterations,BFSEdgeScans,DFSEdgeScans");
                    writer.newLine();
                }
                ScenarioResult[] results = {ek, ff, dinic};
                String[] algorithms = {"Edmonds-Karp", "Ford-Fulkerson", "Dinic"};
                for (int i = 0; i < results.length; i++) {
                    ScenarioResult result = results[i];
                    writer.write(name + "," + reductionPercent + ","
                            + vertices + "," + edges + "," + algorithms[i]
                            + "," + result.flow + "," + result.timeMs + ","
                            + result.iterations + "," + result.bfsScans + ","
                            + result.dfsScans);
                    writer.newLine();
                }
            }
        } catch (IOException e) {
            System.out.println("Could not save congestion results: "
                    + e.getMessage());
        }
    }

    private static class ScenarioResult {
        private final int flow;
        private final double timeMs;
        private final int iterations;
        private final long bfsScans;
        private final long dfsScans;

        ScenarioResult(int flow, double timeMs, int iterations,
                long bfsScans, long dfsScans) {
            this.flow = flow;
            this.timeMs = timeMs;
            this.iterations = iterations;
            this.bfsScans = bfsScans;
            this.dfsScans = dfsScans;
        }
    }
}
