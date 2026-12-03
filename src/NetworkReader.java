
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Set;

public class NetworkReader {

    static Graph readNetwork(String fileName) {

        try (BufferedReader reader =
                Files.newBufferedReader(Paths.get(fileName))) {

            // Read vertex and edge counts.
            String firstLine = reader.readLine();

            if (firstLine == null) {
                throw new IllegalArgumentException(
                        "Input file is empty.");
            }

            String[] header = firstLine.trim().split("\\s+");

            if (header.length != 2) {
                throw new IllegalArgumentException(
                        "First line must contain: vertices edges.");
            }

            int vertices = Integer.parseInt(header[0]);
            int edges = Integer.parseInt(header[1]);

            if (vertices < 2) {
                throw new IllegalArgumentException(
                        "At least 2 vertices are required.");
            }

            if (edges < 0) {
                throw new IllegalArgumentException(
                        "Edge count cannot be negative.");
            }

            // Read source and destination.
            String terminalLine = reader.readLine();

            if (terminalLine == null) {
                throw new IllegalArgumentException(
                        "Source and destination are missing.");
            }

            String[] terminals =
                    terminalLine.trim().split("\\s+");

            if (terminals.length != 2) {
                throw new IllegalArgumentException(
                        "Second line must contain: source destination.");
            }

            int source = Integer.parseInt(terminals[0]);
            int destination = Integer.parseInt(terminals[1]);

            validateVertex(source, vertices);
            validateVertex(destination, vertices);

            if (source == destination) {
                throw new IllegalArgumentException(
                        "Source and destination must be different.");
            }

            Graph graph = new Graph(vertices);
            graph.source = source;
            graph.destination = destination;

            // Track original directed edges to reject duplicates.
            Set<Long> seenEdges = new HashSet<>();

            for (int i = 0; i < edges; i++) {

                String line = reader.readLine();

                if (line == null) {
                    throw new IllegalArgumentException(
                            "Expected " + edges
                            + " edges, but found only " + i + ".");
                }

                String[] parts = line.trim().split("\\s+");

                if (parts.length != 3) {
                    throw new IllegalArgumentException(
                            "Edge line " + (i + 3)
                            + " must contain: from to capacity.");
                }

                int from = Integer.parseInt(parts[0]);
                int to = Integer.parseInt(parts[1]);
                int capacity = Integer.parseInt(parts[2]);

                validateVertex(from, vertices);
                validateVertex(to, vertices);

                if (from == to) {
                    throw new IllegalArgumentException(
                            "Self-loops are not supported: " + from);
                }

                if (capacity <= 0) {
                    throw new IllegalArgumentException(
                            "Capacity must be positive on edge "
                            + from + " -> " + to + ".");
                }

                long key = edgeKey(from, to);

                if (!seenEdges.add(key)) {
                    throw new IllegalArgumentException(
                            "Duplicate directed edge: "
                            + from + " -> " + to + ".");
                }

                graph.addEdge(from, to, capacity);
            }

            // Reject unexpected additional non-empty lines.
            String extraLine;

            while ((extraLine = reader.readLine()) != null) {
                if (!extraLine.trim().isEmpty()) {
                    throw new IllegalArgumentException(
                            "Unexpected data after the declared edges.");
                }
            }

            System.out.println("\nNetwork loaded successfully.");
            System.out.println("Vertices   : " + vertices);
            System.out.println("Edges      : " + edges);
            System.out.println("Source     : " + source);
            System.out.println("Destination: " + destination);

            return graph;

        } catch (IOException e) {
            System.out.println(
                    "\nERROR: Could not read input file: "
                    + e.getMessage());
            return null;

        } catch (NumberFormatException e) {
            System.out.println(
                    "\nERROR: Input contains a value that is not "
                    + "a valid integer.");
            return null;

        } catch (IllegalArgumentException e) {
            System.out.println("\nERROR: " + e.getMessage());
            return null;
        }
    }

    private static void validateVertex(int vertex, int vertices) {
        if (vertex < 0 || vertex >= vertices) {
            throw new IllegalArgumentException(
                    "Vertex " + vertex
                    + " is outside the valid range 0 to "
                    + (vertices - 1) + ".");
        }
    }

    private static long edgeKey(int from, int to) {
        return ((long) from << 32) | (to & 0xffffffffL);
    }
}
