import java.util.ArrayList;
import java.util.List;

public class Graph {

    int vertices;
    int source;
    int destination;

    List<List<Edge>> adjacencyList;

    Graph(int vertices) {

        this.vertices = vertices;

        adjacencyList = new ArrayList<>();

        for (int i = 0; i < vertices; i++) {
            adjacencyList.add(new ArrayList<>());
        }
    }

    void addEdge(int from, int to, int capacity) {

        Edge forward = new Edge(from, to, capacity);
        Edge reverse = new Edge(to, from, 0);

        forward.reverse = reverse;
        reverse.reverse = forward;

        adjacencyList.get(from).add(forward);
        adjacencyList.get(to).add(reverse);
    }

    void displayGraph() {

        System.out.println("\n========== NETWORK GRAPH ==========");

        for (int i = 0; i < vertices; i++) {

            System.out.print(i + " : ");

            for (Edge edge : adjacencyList.get(i)) {

                // Display only original edges
                if (edge.capacity > 0) {

                    System.out.print(
                            edge.to +
                            " (" + edge.capacity + " Mbps)  "
                    );
                }
            }

            System.out.println();
        }
    }

    void resetFlows() {

        for (int i = 0; i < vertices; i++) {

            for (Edge edge : adjacencyList.get(i)) {

                edge.flow = 0;
            }
        }
    }
}   