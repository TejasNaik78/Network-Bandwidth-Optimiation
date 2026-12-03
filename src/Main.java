
import java.util.Scanner;
import java.io.BufferedWriter;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.nio.file.Path;

public class Main {

    private static final Scanner scanner = new Scanner(System.in);
    private static final int BENCHMARK_TRIALS = 5;

    public static void main(String[] args) {

        while (true) {
            System.out.println("\n======================================");
            System.out.println(" NETWORK BANDWIDTH OPTIMIZATION");
            System.out.println("======================================");
            System.out.println("1. Run Edmonds-Karp");
            System.out.println("2. Run Ford-Fulkerson");
            System.out.println("3. Run Dinic");
            System.out.println("4. Generate a Network");
            System.out.println("5. Compare All Algorithms");
            System.out.println("6. Repeated Benchmark");
            System.out.println("7. Run Correctness Tests");
            System.out.println("8. Simulate Capacity Upgrade");
            System.out.println("9. Import GML/GraphML Topology");
            System.out.println("10. Scalability Benchmark");
            System.out.println("11. Congestion Simulation");
            System.out.println("12. Network Reliability Analysis");
            System.out.println("13. Exit");
            System.out.print("Enter your choice: ");

            int choice = readInt();

            switch (choice) {
                case 1:
                    runAlgorithm("../input/generated.txt", 0);
                    break;
                case 2:
                    runAlgorithm("../input/generated.txt", 1);
                    break;
                case 3:
                    runAlgorithm("../input/generated.txt", 2);
                    break;
                case 4:
                    generateNetwork();
                    break;
                case 5:
                    compareAlgorithms("../input/generated.txt");
                    break;
                case 6:
                    repeatedBenchmark("../input/generated.txt");
                    break;
                case 7:
                    new CorrectnessTester().runAll();
                    break;
                case 8:
                    simulateCapacityUpgrade("../input/generated.txt");
                    break;
                case 9:
                    importTopology();
                    break;
                case 10:
                    runScalabilityBenchmark();
                    break;
                case 11:
                    runCongestionSimulation("../input/generated.txt");
                    break;
                case 12:
                    runReliabilityAnalysis("../input/generated.txt");
                    break;
                case 13:
                    System.out.println("Exiting program. Goodbye!");
                    return;
                default:
                    System.out.println("Invalid choice. Enter 1 to 13.");
            }
        }
    }

    private static void runAlgorithm(String fileName, int algorithm) {

        Graph graph = NetworkReader.readNetwork(fileName);

        if (graph == null) {
            System.out.println("Could not load network: " + fileName);
            return;
        }

        System.out.println("\nSource      : " + graph.source);
        System.out.println("Destination : " + graph.destination);

        graph.displayGraph();

        int maximumFlow;

        if (algorithm == 0) {
            System.out.println("\nRunning Edmonds-Karp...");
            maximumFlow = new EdmondsKarp().findMaxFlow(graph);
        } else if (algorithm == 1) {
            System.out.println("\nRunning Ford-Fulkerson...");
            maximumFlow = new FordFulkerson().findMaxFlow(graph);
        } else {
            System.out.println("\nRunning Dinic...");
            maximumFlow = new Dinic().findMaxFlow(graph);
        }

        System.out.println("\nFinal Maximum Bandwidth = "
                + maximumFlow + " Mbps");

        System.out.println("\n--- Minimum Cut Analysis ---");
        new MinCut().findMinimumCut(graph);

        System.out.println("\n--- Saturated Link Analysis ---");
        new BottleneckAnalyzer().analyze(graph);
    }

    private static void simulateCapacityUpgrade(String fileName) {
        Graph originalGraph = NetworkReader.readNetwork(fileName);
        if (originalGraph == null) {
            System.out.println("Could not load network: " + fileName);
            return;
        }

        Dinic baselineAlgorithm = new Dinic();
        int originalFlow = baselineAlgorithm.findMaxFlow(originalGraph, false);
        CapacityUpgradeSimulator simulator = new CapacityUpgradeSimulator();
        java.util.List<Edge> cutEdges =
                simulator.findMinimumCutEdges(originalGraph);

        System.out.println("\n========================================");
        System.out.println("       CAPACITY UPGRADE SIMULATION");
        System.out.println("========================================");
        System.out.println("Current maximum flow: " + originalFlow + " Mbps");
        System.out.println("Minimum-cut links (upgrade candidates):");

        if (cutEdges.isEmpty()) {
            System.out.println("No minimum-cut links were found.");
            return;
        }

        int cutCapacity = 0;
        for (int i = 0; i < cutEdges.size(); i++) {
            Edge edge = cutEdges.get(i);
            cutCapacity += edge.capacity;
            System.out.printf("%d. %d -> %d | %d Mbps%n",
                    i + 1, edge.from, edge.to, edge.capacity);
        }
        System.out.println("Minimum-cut capacity: " + cutCapacity + " Mbps");
        System.out.println("Enter 0 to cancel the simulation.");
        System.out.print("Select a link to upgrade: ");
        int selection = readInt();

        if (selection == 0) {
            System.out.println("Upgrade simulation cancelled.");
            return;
        }
        if (selection < 1 || selection > cutEdges.size()) {
            System.out.println("Invalid link selection.");
            return;
        }

        Edge selected = cutEdges.get(selection - 1);
        System.out.print("Enter new capacity in Mbps (greater than "
                + selected.capacity + "): ");
        int newCapacity = readInt();
        if (newCapacity <= selected.capacity) {
            System.out.println("New capacity must be greater than the current capacity.");
            return;
        }

        Graph upgradedGraph = simulator.createUpgradedCopy(
                originalGraph, selected.from, selected.to, newCapacity);
        int upgradedFlow = new Dinic().findMaxFlow(upgradedGraph, false);
        int improvement = upgradedFlow - originalFlow;

        System.out.println("\nUpgrade result:");
        System.out.println("Link upgraded    : " + selected.from + " -> "
                + selected.to);
        System.out.println("Capacity         : " + selected.capacity
                + " -> " + newCapacity + " Mbps");
        System.out.println("Original flow    : " + originalFlow + " Mbps");
        System.out.println("New maximum flow : " + upgradedFlow + " Mbps");
        System.out.println("Flow improvement : " + improvement + " Mbps");
        if (improvement == 0) {
            System.out.println("Recommendation: another cut still limits the network;"
                    + " upgrading this link alone did not improve flow.");
        } else {
            System.out.println("Recommendation: this simulated upgrade improves"
                    + " the source-to-destination capacity.");
        }
        System.out.println("The input network file was not changed.");
        System.out.println("========================================");
    }

    private static void importTopology() {
        System.out.print("Path to .gml or .graphml file: ");
        scanner.nextLine(); // Consume the line break left by the menu choice.
        String fileName = scanner.nextLine().trim();
        if (fileName.isEmpty()) {
            System.out.println("No topology file path was entered.");
            return;
        }

        TopologyReader.ImportedTopology topology;
        try {
            topology = new TopologyReader().read(Paths.get(fileName));
        } catch (IOException e) {
            System.out.println("Could not import topology: " + e.getMessage());
            return;
        }

        System.out.println("\nHow should the imported links be interpreted?");
        System.out.println("1. Follow the file's direction setting");
        System.out.println("2. Treat every link as two-way (undirected)");
        System.out.println("For Internet Topology Zoo physical maps, option 2 is usually appropriate.");
        System.out.print("Choose 1 or 2: ");
        int directionChoice = readInt();
        if (directionChoice != 1 && directionChoice != 2) {
            System.out.println("Invalid link direction choice.");
            return;
        }
        boolean treatAsUndirected = directionChoice == 2;

        int defaultCapacity = 1;
        if (topology.needsDefaultCapacity()) {
            System.out.println("Some links do not include capacity or bandwidth.");
            System.out.println("Enter an assumed capacity for those links."
                    + " This value is not a measured real-world bandwidth.");
            System.out.print("Assumed capacity (Mbps): ");
            defaultCapacity = readInt();
            if (defaultCapacity <= 0) {
                System.out.println("Capacity must be a positive whole number.");
                return;
            }
        }

        System.out.println("\nTopology imported successfully.");
        System.out.println("Vertices: " + topology.getVertexCount());
        System.out.println("Edges   : " + topology.getEdgeCount());
        topology.displayVertices();

        System.out.print("Source vertex number: ");
        int source = readInt();
        System.out.print("Destination vertex number: ");
        int destination = readInt();
        if (source < 0 || source >= topology.getVertexCount()
                || destination < 0 || destination >= topology.getVertexCount()
                || source == destination) {
            System.out.println("Choose two different valid vertex numbers.");
            return;
        }

        Graph importedGraph = topology.createGraph(
                source, destination, defaultCapacity, treatAsUndirected);
        System.out.println("Link interpretation: "
                + (treatAsUndirected ? "two-way" : "file directions"));
        System.out.println("\nRunning all three algorithms on imported topology...");
        compareGraph(importedGraph, topology.getEdgeCount());
    }

    private static void runScalabilityBenchmark() {
        System.out.print("Number of network sizes to test (2-8): ");
        int sizeCount = readInt();
        if (sizeCount < 2 || sizeCount > 8) {
            System.out.println("Choose between 2 and 8 network sizes.");
            return;
        }

        int[] vertices = new int[sizeCount];
        int[] edges = new int[sizeCount];
        for (int i = 0; i < sizeCount; i++) {
            System.out.println("\nNetwork size " + (i + 1) + ":");
            System.out.print("Number of vertices: ");
            vertices[i] = readInt();
            System.out.print("Number of directed edges: ");
            edges[i] = readInt();

            long maximumEdges = (long) (vertices[i] - 1)
                    * (vertices[i] - 1) - (vertices[i] - 2L);
            if (vertices[i] < 2 || edges[i] < vertices[i] - 1
                    || edges[i] > maximumEdges) {
                System.out.println("For this size, edges must be between V-1 and "
                        + maximumEdges + ". No benchmark was run.");
                return;
            }
        }

        System.out.print("Maximum link capacity (Mbps): ");
        int maxCapacity = readInt();
        if (maxCapacity < 1) {
            System.out.println("Maximum capacity must be positive.");
            return;
        }
        System.out.print("Measured trials per size (1-20): ");
        int trials = readInt();
        if (trials < 1 || trials > 20) {
            System.out.println("Choose between 1 and 20 measured trials.");
            return;
        }

        new ScalabilityBenchmark().run(vertices, edges, maxCapacity, trials);
    }

    private static void runCongestionSimulation(String fileName) {
        Graph graph = NetworkReader.readNetwork(fileName);
        if (graph == null) {
            System.out.println("Could not load network: " + fileName);
            return;
        }

        System.out.println("Enter capacity reduction percentages for the scenarios.");
        System.out.print("Moderate congestion reduction (1-98%): ");
        int moderateReduction = readInt();
        System.out.print("Heavy congestion reduction (greater than moderate, up to 99%): ");
        int heavyReduction = readInt();
        if (moderateReduction < 1 || moderateReduction > 98
                || heavyReduction <= moderateReduction
                || heavyReduction > 99) {
            System.out.println("Use a moderate reduction from 1 to 98 and a "
                    + "greater heavy reduction up to 99.");
            return;
        }

        new CongestionSimulator().run(
                graph, moderateReduction, heavyReduction);
    }

    private static void runReliabilityAnalysis(String fileName) {
        Graph graph = NetworkReader.readNetwork(fileName);
        if (graph == null) {
            System.out.println("Could not load network: " + fileName);
            return;
        }

        ReliabilityAnalyzer analyzer = new ReliabilityAnalyzer();
        System.out.println("\n1. Simulate one or more link failures");
        System.out.println("2. Simulate a router failure");
        System.out.println("0. Back to main menu");
        System.out.print("Choose a failure scenario: ");
        int mode = readInt();
        if (mode == 0) return;

        if (mode == 1) {
            int linkCount = analyzer.getLinkCount(graph);
            if (linkCount == 0) {
                System.out.println("The network has no links to fail.");
                return;
            }
            analyzer.displayLinks(graph);
            System.out.print("How many links should fail (1-"
                    + linkCount + "): ");
            int failureCount = readInt();
            if (failureCount < 1 || failureCount > linkCount) {
                System.out.println("Invalid number of link failures.");
                return;
            }
            int[] failedLinks = new int[failureCount];
            boolean[] selected = new boolean[linkCount + 1];
            for (int i = 0; i < failureCount; i++) {
                System.out.print("Enter link number to fail "
                        + (i + 1) + ": ");
                int linkNumber = readInt();
                if (linkNumber < 1 || linkNumber > linkCount
                        || selected[linkNumber]) {
                    System.out.println("Choose a valid link number that "
                            + "has not already been selected.");
                    return;
                }
                selected[linkNumber] = true;
                failedLinks[i] = linkNumber;
            }
            boolean restore = askToRestore();
            analyzer.simulateLinkFailures(graph, failedLinks, restore);
        } else if (mode == 2) {
            System.out.println("Valid router numbers: 0 to "
                    + (graph.vertices - 1));
            System.out.print("Enter router number to fail: ");
            int router = readInt();
            if (router < 0 || router >= graph.vertices) {
                System.out.println("Invalid router number.");
                return;
            }
            boolean restore = askToRestore();
            analyzer.simulateRouterFailure(graph, router, restore);
        } else {
            System.out.println("Invalid failure scenario.");
        }
    }

    private static boolean askToRestore() {
        System.out.print("Restore failed components after analysis? (1=yes, 0=no): ");
        int choice = readInt();
        if (choice != 0 && choice != 1) {
            System.out.println("Invalid choice; restoration will be included.");
            return true;
        }
        return choice == 1;
    }

    private static void compareAlgorithms(String fileName) {
        Graph graph = NetworkReader.readNetwork(fileName);
        if (graph == null) {
            System.out.println("Unable to load network for comparison.");
            return;
        }

        int edgeCount = readEdgeCount(fileName);

        if (edgeCount < 0) {
            System.out.println("Unable to determine edge count.");
            return;
        }

        compareGraph(graph, edgeCount);
    }

    private static void compareGraph(Graph graph, int edgeCount) {
        Graph graphEK = copyGraph(graph);
        Graph graphFF = copyGraph(graph);
        Graph graphDinic = copyGraph(graph);

        EdmondsKarp ek = new EdmondsKarp();
        FordFulkerson ff = new FordFulkerson();
        Dinic dinic = new Dinic();

        int flowEK = ek.findMaxFlow(graphEK, false);
        int flowFF = ff.findMaxFlow(graphFF, false);
        int flowDinic = dinic.findMaxFlow(graphDinic, false);

        System.out.println("\n======================================");
        System.out.println("       ALGORITHM COMPARISON");
        System.out.println("======================================");
        System.out.println("Vertices    : " + graph.vertices);
        System.out.println("Edges       : " + edgeCount);
        System.out.println("Source      : " + graph.source);
        System.out.println("Destination : " + graph.destination);

        printComparison(
                flowEK, ek.getAugmentations(), ek.getExecutionTimeMs(),
                flowFF, ff.getAugmentations(), ff.getExecutionTimeMs(),
                flowDinic, dinic.getPhases(), dinic.getExecutionTimeMs());

        if (flowEK == flowFF && flowEK == flowDinic) {
            System.out.println("\nVerification: All three algorithms agree.");
        } else {
            System.out.println("\nWARNING: Maximum flow results differ!");
        }

        saveBenchmarkResults(
                graph.vertices, edgeCount,
                flowEK, ek.getAugmentations(), ek.getExecutionTimeMs(),
                flowFF, ff.getAugmentations(), ff.getExecutionTimeMs(),
                flowDinic, dinic.getPhases(), dinic.getExecutionTimeMs());

        System.out.println("========================================");
    }

    private static Graph copyGraph(Graph original) {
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

    private static void repeatedBenchmark(String fileName) {

        int edgeCount = readEdgeCount(fileName);

        if (edgeCount < 0) {
            System.out.println("Unable to read the network edge count.");
            return;
        }

        Graph initialGraph = NetworkReader.readNetwork(fileName);

        if (initialGraph == null) {
            System.out.println("Unable to load network.");
            return;
        }

        int vertices = initialGraph.vertices;

        System.out.println("\n======================================");
        System.out.println("       REPEATED BENCHMARK");
        System.out.println("======================================");
        System.out.println("Vertices        : " + vertices);
        System.out.println("Edges           : " + edgeCount);
        System.out.println("Measured trials : " + BENCHMARK_TRIALS);
        System.out.println("Warm-up runs    : 1 per algorithm");
        System.out.println("\nWarming up algorithms...");

        // Warm-up runs use separate graphs and are not included
        // in the recorded measurements.
        Graph warmEKGraph = NetworkReader.readNetwork(fileName);
        Graph warmFFGraph = NetworkReader.readNetwork(fileName);
        Graph warmDinicGraph = NetworkReader.readNetwork(fileName);

        if (warmEKGraph == null || warmFFGraph == null
                || warmDinicGraph == null) {
            System.out.println("Unable to load warm-up graphs.");
            return;
        }

        new EdmondsKarp().findMaxFlow(warmEKGraph, false);
        new FordFulkerson().findMaxFlow(warmFFGraph, false);
        new Dinic().findMaxFlow(warmDinicGraph, false);

        double[] ekTimes = new double[BENCHMARK_TRIALS];
        double[] ffTimes = new double[BENCHMARK_TRIALS];
        double[] dinicTimes = new double[BENCHMARK_TRIALS];

        double totalEkAugmentations = 0;
        double totalFfAugmentations = 0;
        double totalDinicPhases = 0;

        int expectedFlow = -1;
        boolean allFlowsAgree = true;

        for (int trial = 0; trial < BENCHMARK_TRIALS; trial++) {

            Graph graphEK = NetworkReader.readNetwork(fileName);
            Graph graphFF = NetworkReader.readNetwork(fileName);
            Graph graphDinic = NetworkReader.readNetwork(fileName);

            if (graphEK == null || graphFF == null || graphDinic == null) {
                System.out.println("Unable to load trial graphs.");
                return;
            }

            EdmondsKarp ek = new EdmondsKarp();
            FordFulkerson ff = new FordFulkerson();
            Dinic dinic = new Dinic();

            int flowEK;
            int flowFF;
            int flowDinic;

            // Alternate which algorithm runs first to reduce
            // systematic ordering bias.
            if (trial % 2 == 0) {
                flowEK = ek.findMaxFlow(graphEK, false);
                flowFF = ff.findMaxFlow(graphFF, false);
                flowDinic = dinic.findMaxFlow(graphDinic, false);
            } else {
                flowDinic = dinic.findMaxFlow(graphDinic, false);
                flowFF = ff.findMaxFlow(graphFF, false);
                flowEK = ek.findMaxFlow(graphEK, false);
            }

            ekTimes[trial] = ek.getExecutionTimeMs();
            ffTimes[trial] = ff.getExecutionTimeMs();
            dinicTimes[trial] = dinic.getExecutionTimeMs();

            totalEkAugmentations += ek.getAugmentations();
            totalFfAugmentations += ff.getAugmentations();
            totalDinicPhases += dinic.getPhases();

            if (flowEK != flowFF || flowEK != flowDinic) {
                allFlowsAgree = false;
            }

            if (expectedFlow == -1) {
                expectedFlow = flowEK;
            }

            if (flowEK != expectedFlow || flowFF != expectedFlow
                    || flowDinic != expectedFlow) {
                allFlowsAgree = false;
            }

            System.out.printf(
                    "Trial %d/%d completed. EK: %.4f ms, FF: %.4f ms, Dinic: %.4f ms%n",
                    trial + 1, BENCHMARK_TRIALS,
                    ekTimes[trial], ffTimes[trial], dinicTimes[trial]);
        }

        double avgEK = average(ekTimes);
        double avgFF = average(ffTimes);

        double minEK = minimum(ekTimes);
        double maxEK = maximum(ekTimes);
        double minFF = minimum(ffTimes);
        double maxFF = maximum(ffTimes);
        double avgDinic = average(dinicTimes);
        double minDinic = minimum(dinicTimes);
        double maxDinic = maximum(dinicTimes);

        double avgEkAugmentations =
                totalEkAugmentations / BENCHMARK_TRIALS;
        double avgFfAugmentations =
                totalFfAugmentations / BENCHMARK_TRIALS;
        double avgDinicPhases = totalDinicPhases / BENCHMARK_TRIALS;

        System.out.println("\n============= AVERAGE RESULTS =============");
        System.out.printf("%-25s %-16s %-16s %-16s%n",
                "Metric", "Edmonds-Karp", "Ford-Fulkerson", "Dinic");
        System.out.printf("%-25s %-16d %-16d %-16d%n",
                "Maximum flow (Mbps)", expectedFlow, expectedFlow, expectedFlow);
        System.out.printf("%-25s %-16.2f %-16.2f %-16.2f%n",
                "Avg augmentations",
                avgEkAugmentations, avgFfAugmentations, avgDinicPhases);
        System.out.printf("%-25s %-16.4f %-16.4f %-16.4f%n",
                "Average time (ms)", avgEK, avgFF, avgDinic);
        System.out.printf("%-25s %-16.4f %-16.4f %-16.4f%n",
                "Minimum time (ms)", minEK, minFF, minDinic);
        System.out.printf("%-25s %-16.4f %-16.4f %-16.4f%n",
                "Maximum time (ms)", maxEK, maxFF, maxDinic);

        System.out.println("\nFlow verification: "
                + (allFlowsAgree
                ? "PASSED - all measured flows agree."
                : "FAILED - investigate differing results."));

        saveRepeatedResults(
                vertices, edgeCount, BENCHMARK_TRIALS, expectedFlow,
                avgEkAugmentations, avgEK, minEK, maxEK,
                avgFfAugmentations, avgFF, minFF, maxFF,
                avgDinicPhases, avgDinic, minDinic, maxDinic);

        System.out.println("============================================");
    }

    private static void printComparison(
            int flowEK, int augEK, double timeEK,
            int flowFF, int augFF, double timeFF,
            int flowDinic, int phasesDinic, double timeDinic) {

        System.out.println("\n--------------- RESULTS ---------------");
        System.out.printf("%-22s %-16s %-16s %-16s%n",
                "Metric", "Edmonds-Karp", "Ford-Fulkerson", "Dinic");
        System.out.printf("%-22s %-16d %-16d %-16d%n",
                "Maximum Flow (Mbps)", flowEK, flowFF, flowDinic);
        System.out.printf("%-22s %-16d %-16d %-16d%n",
                "Augmentations / phases", augEK, augFF, phasesDinic);
        System.out.printf("%-22s %-16.4f %-16.4f %-16.4f%n",
                "Time (ms)", timeEK, timeFF, timeDinic);
    }

    private static void generateNetwork() {

        System.out.print("Number of vertices: ");
        int vertices = readInt();

        System.out.print("Number of directed edges: ");
        int edges = readInt();

        System.out.print("Maximum link capacity (Mbps): ");
        int maxCapacity = readInt();

        NetworkGenerator.generate(
                "../input/generated.txt",
                vertices, edges, maxCapacity);
    }

    private static int readInt() {
        while (!scanner.hasNextInt()) {
            System.out.print("Please enter a valid whole number: ");
            scanner.next();
        }
        return scanner.nextInt();
    }

    private static int readEdgeCount(String fileName) {

        Path path = Paths.get(fileName);

        try (BufferedReader reader = Files.newBufferedReader(path)) {
            String firstLine = reader.readLine();

            if (firstLine == null) {
                return -1;
            }

            String[] parts = firstLine.trim().split("\\s+");

            if (parts.length != 2) {
                return -1;
            }

            int edges = Integer.parseInt(parts[1]);
            return edges >= 0 ? edges : -1;

        } catch (IOException | NumberFormatException e) {
            System.out.println(
                    "Error reading edge count: " + e.getMessage());
            return -1;
        }
    }

    private static double average(double[] values) {
        double total = 0;

        for (double value : values) {
            total += value;
        }

        return total / values.length;
    }

    private static double minimum(double[] values) {
        double result = Double.POSITIVE_INFINITY;

        for (double value : values) {
            result = Math.min(result, value);
        }

        return result;
    }

    private static double maximum(double[] values) {
        double result = Double.NEGATIVE_INFINITY;

        for (double value : values) {
            result = Math.max(result, value);
        }

        return result;
    }

    private static void saveBenchmarkResults(
            int vertices, int edges,
            int flowEK, int augmentationsEK, double timeEK,
            int flowFF, int augmentationsFF, double timeFF,
            int flowDinic, int phasesDinic, double timeDinic) {

        Path path = Paths.get("../output/benchmark_results.csv");

        try {
            if (path.getParent() != null) {
                Files.createDirectories(path.getParent());
            }

            boolean writeHeader =
                    !Files.exists(path) || Files.size(path) == 0;

            try (BufferedWriter writer = Files.newBufferedWriter(
                    path,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND)) {

                if (writeHeader) {
                    writer.write(
                            "Vertices,Edges,Algorithm,MaximumFlowMbps,"
                            + "Augmentations,ExecutionTimeMs");
                    writer.newLine();
                }

                writer.write(vertices + "," + edges
                        + ",Edmonds-Karp," + flowEK + ","
                        + augmentationsEK + "," + timeEK);
                writer.newLine();

                writer.write(vertices + "," + edges
                        + ",Ford-Fulkerson," + flowFF + ","
                        + augmentationsFF + "," + timeFF);
                writer.newLine();

                writer.write(vertices + "," + edges
                        + ",Dinic," + flowDinic + ","
                        + phasesDinic + "," + timeDinic);
                writer.newLine();
            }

            System.out.println(
                    "Single-run results saved to "
                    + path.toAbsolutePath());

        } catch (IOException e) {
            System.out.println(
                    "Could not save benchmark results: " + e.getMessage());
        }
    }

    private static void saveRepeatedResults(
            int vertices, int edges, int trials, int flow,
            double avgAugEK, double avgTimeEK,
            double minTimeEK, double maxTimeEK,
            double avgAugFF, double avgTimeFF,
            double minTimeFF, double maxTimeFF,
            double avgPhasesDinic, double avgTimeDinic,
            double minTimeDinic, double maxTimeDinic) {

        Path path = Paths.get("../output/repeated_benchmark_results.csv");

        try {
            if (path.getParent() != null) {
                Files.createDirectories(path.getParent());
            }

            boolean writeHeader =
                    !Files.exists(path) || Files.size(path) == 0;

            try (BufferedWriter writer = Files.newBufferedWriter(
                    path,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND)) {

                if (writeHeader) {
                    writer.write(
                            "Vertices,Edges,Trials,Algorithm,MaximumFlowMbps,"
                            + "AverageAugmentations,AverageTimeMs,"
                            + "MinimumTimeMs,MaximumTimeMs");
                    writer.newLine();
                }

                writer.write(vertices + "," + edges + "," + trials
                        + ",Edmonds-Karp," + flow + ","
                        + avgAugEK + "," + avgTimeEK + ","
                        + minTimeEK + "," + maxTimeEK);
                writer.newLine();

                writer.write(vertices + "," + edges + "," + trials
                        + ",Ford-Fulkerson," + flow + ","
                        + avgAugFF + "," + avgTimeFF + ","
                        + minTimeFF + "," + maxTimeFF);
                writer.newLine();

                writer.write(vertices + "," + edges + "," + trials
                        + ",Dinic," + flow + ","
                        + avgPhasesDinic + "," + avgTimeDinic + ","
                        + minTimeDinic + "," + maxTimeDinic);
                writer.newLine();
            }

            System.out.println(
                    "Repeated benchmark saved to "
                    + path.toAbsolutePath());

        } catch (IOException e) {
            System.out.println(
                    "Could not save repeated benchmark: " + e.getMessage());
        }
    }
}
