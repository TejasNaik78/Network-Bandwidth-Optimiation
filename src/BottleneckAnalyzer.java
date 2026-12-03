public class BottleneckAnalyzer {

    public void analyze(Graph graph) {

        int criticalLinks = 0;

        System.out.println("\n========================================");
        System.out.println("       BOTTLENECK LINK ANALYSIS");
        System.out.println("========================================");

        System.out.println("\nSaturated / Critical Links:");

        for (int i = 0; i < graph.vertices; i++) {

            for (Edge edge : graph.adjacencyList.get(i)) {

                // Consider only original network edges
                if (edge.capacity > 0) {

                    if (edge.flow == edge.capacity) {

                        System.out.println(
                                "\n" + edge.from
                                        + " -> " + edge.to
                        );

                        System.out.println(
                                "Capacity : "
                                        + edge.capacity
                                        + " Mbps"
                        );

                        System.out.println(
                                "Flow     : "
                                        + edge.flow
                                        + " Mbps"
                        );

                        criticalLinks++;
                    }
                }
            }
        }

        if (criticalLinks == 0) {

            System.out.println(
                    "\nNo saturated links found."
            );
        }

        System.out.println(
                "\nTotal Critical Links : "
                        + criticalLinks
        );

        System.out.println(
                "========================================"
        );
    }
}