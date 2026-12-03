# Network Bandwidth Optimization Using Maximum Flow and Minimum Cut Algorithms

## 1. Project Overview
This project simulates an Internet Service Provider (ISP) network using a directed graph. Each edge represents a network link, and its capacity represents the maximum bandwidth available on that link.

The project calculates the maximum possible bandwidth between a source and a destination using three algorithms: Edmonds-Karp, Ford-Fulkerson, and Dinic. It also identifies the minimum cut, analyzes saturated links, generates test networks, and compares algorithm performance.

## 2. Objectives
- Model an ISP network using graph data structures.
- Calculate maximum network flow using Edmonds-Karp, Ford-Fulkerson, and Dinic algorithms.
- Run built-in correctness checks against known flows and minimum-cut capacities.
- Simulate a capacity upgrade on a minimum-cut link and measure its effect on maximum flow.
- Import GML and GraphML topologies, map their node IDs, and compare the flow algorithms.
- Benchmark all three algorithms across multiple generated network sizes.
- Simulate normal, moderate, and heavy capacity-restriction scenarios.
- Analyze one or more link failures, router failures, and restoration.
- Identify the minimum cut and its capacity.
- Analyze saturated network links.
- Generate random networks for performance testing.
- Compare algorithm execution time and iteration counts (augmentations for Edmonds-Karp and Ford-Fulkerson, BFS phases for Dinic).

## 3. Technologies Used
- Programming Language: Java
- IDE: Visual Studio Code
- Data Structure: Directed graph using adjacency lists
- Input/Output: Text files and CSV files
- Interface: Command-line menu

## 4. Algorithms Used

### Edmonds-Karp Algorithm
Edmonds-Karp is an implementation of the Ford-Fulkerson method that uses Breadth-First Search (BFS) to find augmenting paths. It has a time complexity of O(VE²), where V is the number of vertices and E is the number of edges.

### Ford-Fulkerson Algorithm
Ford-Fulkerson repeatedly finds augmenting paths in the residual network and increases the total flow. This project uses an iterative Depth-First Search (DFS) approach to find paths.

### Dinic's Algorithm
Dinic repeatedly builds a level graph with BFS, then uses DFS to send a blocking flow through that level graph. The implementation reports BFS phases, DFS operations, and execution time. Its general time complexity is O(V^2 E).

### Minimum Cut
The minimum cut identifies the network links whose removal separates the source from the destination. The minimum cut capacity equals the maximum flow value.

## 5. Project Structure
- `src/` — Java source files.
- `input/` — Network input files.
- `output/` — Benchmark result files.
- `Edge.java` — Represents network edges and residual capacities.
- `Graph.java` — Stores the network graph.
- `NetworkReader.java` — Reads and validates input files.
- `NetworkGenerator.java` — Generates random networks.
- `EdmondsKarp.java` — Implements the BFS-based algorithm.
- `FordFulkerson.java` — Implements the iterative DFS-based algorithm.
- `Dinic.java` — Implements the BFS level graph and DFS blocking-flow algorithm.
- `CorrectnessTester.java` — Checks known network cases, algorithm agreement, min-cut equality, and invalid input handling.
- `CapacityUpgradeSimulator.java` — Lists minimum-cut links and creates an in-memory graph copy for a capacity-upgrade simulation.
- `TopologyReader.java` — Imports GML and GraphML node, edge, label, direction, and capacity data.
- `ScalabilityBenchmark.java` — Runs repeated measurements over several network sizes and saves timing and operation metrics.
- `CongestionSimulator.java` — Scales link capacities for congestion scenarios and compares all three algorithms.
- `ReliabilityAnalyzer.java` — Simulates failed links or routers, compares resulting flow, and optionally verifies restoration.
- `MinCut.java` — Calculates the minimum cut.
- `BottleneckAnalyzer.java` — Identifies saturated network links.
- `Main.java` — Provides the command-line menu and execution flow.

## 6. Input File Format
The first line contains the number of vertices and edges. The second line contains the source and destination vertices. Each remaining line specifies an edge's starting vertex, ending vertex, and capacity.

Example:

    4 4
    0 3
    0 1 100
    0 2 80
    1 3 70
    2 3 60

For this example, the maximum flow is 130 units.

## 7. How to Compile and Run
Open the terminal in Visual Studio Code and execute:

    cd "C:\Tejas Vit\Sem 3\DAA\NetworkBandwidthOptimization\src"
    javac *.java
    java Main

Follow the menu instructions to run an algorithm, generate a network, compare all three algorithms, perform repeated benchmarks, run automatic correctness tests (menu option 7), simulate a minimum-cut link upgrade (menu option 8), import a GML/GraphML file (menu option 9), run a multi-size scalability benchmark (menu option 10), simulate capacity restrictions (menu option 11), or analyze network failures and restoration (menu option 12). During import, choose whether to honor the file's direction or model every link as two-way. The two-way option is suitable for undirected physical topology maps such as Internet Topology Zoo networks. Self-loops are skipped because they cannot contribute to source-to-destination flow. The reliability analysis supports multiple link failures or a router failure and can recalculate flow after restoring the network. Results are appended to `output/reliability_results.csv`. The scalability benchmark reports average, minimum, and maximum time, iterations, BFS edge scans, DFS operations, flow agreement, and percentage speedup relative to Edmonds-Karp. Results are appended to `output/scalability_benchmark_results.csv`. Congestion simulation applies user-selected capacity reductions for moderate and heavy scenarios and appends its results to `output/congestion_scenario_results.csv`. These are capacity-restriction scenarios, not packet-level or TCP congestion-control simulations. If imported links have no capacity or bandwidth field, the program asks for a clearly labeled assumed capacity; it does not claim that this is measured bandwidth. Undirected links are represented as two directed links with the same capacity, so the model does not impose a shared bidirectional capacity limit.

## 8. Benchmarking
The project compares the algorithms using execution time, iteration counts (augmentations for Edmonds-Karp and Ford-Fulkerson, BFS phases for Dinic), and maximum flow. Repeated benchmarking performs a warm-up followed by multiple measured trials and reports average, minimum, and maximum execution times.

In the tested network containing 5,000 vertices and 25,000 edges, both algorithms calculated a maximum flow of 1,824 units. In one repeated benchmark, Edmonds-Karp averaged approximately 28.71 ms, while Ford-Fulkerson averaged approximately 885.56 ms.

These results are specific to the generated network and the test environment. Execution times may vary between runs.

## 9. Input Validation
The program checks input structure, vertex ranges, positive capacities, duplicate directed edges, self-loops, and the expected number of edges. Invalid network files are rejected with an error message.

## 10. Conclusion
This project demonstrates how maximum-flow and minimum-cut algorithms can help analyze network bandwidth. It compares two approaches to finding maximum flow and provides tools for generating networks, validating input, analyzing saturated links, and measuring performance.
