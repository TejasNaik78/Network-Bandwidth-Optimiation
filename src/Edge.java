public class Edge {

    int from;
    int to;
    int capacity;
    int flow;

    Edge reverse;

    Edge(int from, int to, int capacity) {
        this.from = from;
        this.to = to;
        this.capacity = capacity;
        this.flow = 0;
    }

    int getResidualCapacity() {
        return capacity - flow;
    }
}