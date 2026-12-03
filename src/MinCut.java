import java.util.LinkedList;
import java.util.Queue;

public class MinCut {

    public void findMinimumCut(Graph graph) {

        boolean[] reachable = new boolean[graph.vertices];

        Queue<Integer> queue = new LinkedList<>();

        int source = graph.source;

        queue.add(source);
        reachable[source] = true;

        // BFS on the final residual graph
        while (!queue.isEmpty()) {

            int current = queue.poll();

            for (Edge edge : graph.adjacencyList.get(current)) {

                if (!reachable[edge.to]
                        && edge.getResidualCapacity() > 0) {

                    reachable[edge.to] = true;
                    queue.add(edge.to);
                }
            }
        }

        int minimumCutCapacity = 0;

        System.out.println("\n========================================");
        System.out.println("           MINIMUM CUT");
        System.out.println("========================================");

        System.out.println("\nReachable vertices from source:");

        for (int i = 0; i < graph.vertices; i++) {

            if (reachable[i]) {
                System.out.print(i + " ");
            }
        }

        System.out.println("\n\nCut Edges:");

        boolean foundCutEdge = false;

        for (int i = 0; i < graph.vertices; i++) {

            for (Edge edge : graph.adjacencyList.get(i)) {

                // Only original edges
                if (edge.capacity > 0
                        && reachable[edge.from]
                        && !reachable[edge.to]) {

                    System.out.println(
                            edge.from + " -> " + edge.to
                                    + " | Capacity: "
                                    + edge.capacity
                                    + " Mbps"
                    );

                    minimumCutCapacity += edge.capacity;

                    foundCutEdge = true;
                }
            }
        }

        if (!foundCutEdge) {
            System.out.println("No cut edges found.");
        }

        System.out.println(
                "\nMinimum Cut Capacity: "
                        + minimumCutCapacity
                        + " Mbps"
        );

        System.out.println(
                "========================================"
        );
    }
}