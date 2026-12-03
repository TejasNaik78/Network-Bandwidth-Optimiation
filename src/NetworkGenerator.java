
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

public class NetworkGenerator {

    private static final Random RANDOM = new Random();

    public static void generate(
            String fileName,
            int vertices,
            int edges,
            int maxCapacity) {

        if (vertices < 2) {
            System.out.println("Vertices must be at least 2.");
            return;
        }

        long maxEdges = (long) (vertices - 1) * (vertices - 1)
                - (vertices - 2);

        if (edges < vertices - 1 || edges > maxEdges) {
            System.out.println(
                    "Edges must be between V-1 and " + maxEdges + ".");
            return;
        }

        if (maxCapacity < 1) {
            System.out.println("Maximum capacity must be positive.");
            return;
        }

        Path path = Paths.get(fileName);

        try {
            if (path.getParent() != null) {
                Files.createDirectories(path.getParent());
            }

            Set<Long> usedEdges = new HashSet<>();

            try (BufferedWriter writer = Files.newBufferedWriter(path)) {

                int source = 0;
                int destination = vertices - 1;

                writer.write(vertices + " " + edges);
                writer.newLine();
                writer.write(source + " " + destination);
                writer.newLine();

                int generated = 0;

                // Guarantee a path from source to destination.
                for (int u = 0; u < vertices - 1; u++) {
                    int v = u + 1;

                    writeEdge(writer, u, v, maxCapacity);
                    usedEdges.add(edgeKey(u, v));
                    generated++;
                }

                // Generate additional unique directed edges.
                while (generated < edges) {
                    int u = RANDOM.nextInt(vertices);
                    int v = RANDOM.nextInt(vertices);

                    if (u == v || v == source
                            || u == destination) {
                        continue;
                    }

                    if (!usedEdges.add(edgeKey(u, v))) {
                        continue;
                    }

                    writeEdge(writer, u, v, maxCapacity);
                    generated++;
                }
            }

            System.out.println("Network generated successfully.");
            System.out.println("Vertices: " + vertices);
            System.out.println("Edges: " + edges);
            System.out.println("Source: 0");
            System.out.println("Destination: " + (vertices - 1));
            System.out.println("Saved to: " + path.toAbsolutePath());

        } catch (IOException e) {
            System.out.println("Error generating network: "
                    + e.getMessage());
        }
    }

    private static void writeEdge(
            BufferedWriter writer,
            int from,
            int to,
            int maxCapacity) throws IOException {

        int capacity = RANDOM.nextInt(maxCapacity) + 1;

        writer.write(from + " " + to + " " + capacity);
        writer.newLine();
    }

    private static long edgeKey(int from, int to) {
        return ((long) from << 32) | (to & 0xffffffffL);
    }
}
