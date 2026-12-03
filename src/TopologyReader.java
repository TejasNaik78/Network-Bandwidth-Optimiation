import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/** Imports basic GML and GraphML topologies into the project's graph model. */
public class TopologyReader {

    private static final Pattern FIELD = Pattern.compile(
            "(?m)\\b([A-Za-z_][A-Za-z0-9_]*)\\s+(\"(?:\\\\.|[^\"])*\"|[^\\s\\]]+)");
    private static final Pattern BLOCK_START = Pattern.compile("\\b(node|edge)\\s*\\[");

    public ImportedTopology read(Path file) throws IOException {
        String fileName = file.getFileName().toString().toLowerCase();
        if (fileName.endsWith(".graphml") || fileName.endsWith(".xml")) {
            try {
                return readGraphMl(file);
            } catch (Exception e) {
                throw new IOException("Could not parse GraphML: "
                        + e.getMessage(), e);
            }
        }
        if (fileName.endsWith(".gml")) {
            return readGml(file);
        }
        throw new IOException("Use a .gml, .graphml, or .xml topology file.");
    }

    private ImportedTopology readGraphMl(Path file) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);
        Document document = factory.newDocumentBuilder().parse(file.toFile());

        Map<String, String> keyNames = new HashMap<>();
        NodeList keys = document.getElementsByTagNameNS("*", "key");
        for (int i = 0; i < keys.getLength(); i++) {
            Element key = (Element) keys.item(i);
            keyNames.put(key.getAttribute("id"), key.getAttribute("attr.name"));
        }

        List<String> ids = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        Map<String, Integer> vertexIndex = new HashMap<>();
        NodeList nodes = document.getElementsByTagNameNS("*", "node");
        for (int i = 0; i < nodes.getLength(); i++) {
            Element node = (Element) nodes.item(i);
            String id = requiredAttribute(node, "id");
            String label = findData(node, keyNames, "label", "name");
            addNode(id, label, ids, labels, vertexIndex);
        }

        List<TopologyEdge> edges = new ArrayList<>();
        NodeList graphElements = document.getElementsByTagNameNS("*", "graph");
        boolean graphDirected = graphElements.getLength() == 0
                || !"undirected".equalsIgnoreCase(
                        ((Element) graphElements.item(0))
                                .getAttribute("edgedefault"));
        NodeList edgeElements = document.getElementsByTagNameNS("*", "edge");
        for (int i = 0; i < edgeElements.getLength(); i++) {
            Element edge = (Element) edgeElements.item(i);
            String source = requiredAttribute(edge, "source");
            String target = requiredAttribute(edge, "target");
            int from = requireVertex(vertexIndex, source);
            int to = requireVertex(vertexIndex, target);
            String capacity = firstNonEmpty(
                    edge.getAttribute("capacity"), edge.getAttribute("bandwidth"),
                    findData(edge, keyNames, "capacity", "bandwidth"));
            boolean directed = graphDirected;
            if (edge.hasAttribute("directed")) {
                directed = Boolean.parseBoolean(edge.getAttribute("directed"));
            }
            edges.add(new TopologyEdge(from, to, parseCapacity(capacity), directed));
        }
        return finish(ids, labels, edges);
    }

    private ImportedTopology readGml(Path file) throws IOException {
        String text = Files.readString(file);
        List<String> ids = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        Map<String, Integer> vertexIndex = new HashMap<>();
        List<String> edgeBlocks = new ArrayList<>();
        String graphDirectedValue = field(text, "directed");
        boolean graphDirected = graphDirectedValue == null
                || !("0".equals(graphDirectedValue)
                        || "false".equalsIgnoreCase(graphDirectedValue));
        Matcher starts = BLOCK_START.matcher(text);
        while (starts.find()) {
            int openBracket = starts.end() - 1;
            int end = matchingBracket(text, openBracket);
            if (end < 0) {
                throw new IOException("Unclosed " + starts.group(1) + " block.");
            }
            String block = text.substring(openBracket + 1, end);
            if ("node".equals(starts.group(1))) {
                String id = field(block, "id");
                if (id == null) {
                    throw new IOException("A GML node is missing its id.");
                }
                addNode(id, field(block, "label"), ids, labels, vertexIndex);
            } else {
                edgeBlocks.add(block);
            }
            starts.region(end + 1, text.length());
        }

        List<TopologyEdge> edges = new ArrayList<>();
        for (String block : edgeBlocks) {
            String source = field(block, "source");
            String target = field(block, "target");
            if (source == null || target == null) {
                throw new IOException("A GML edge is missing source or target.");
            }
            String capacity = firstNonEmpty(field(block, "capacity"),
                    field(block, "bandwidth"));
            String edgeDirectedValue = field(block, "directed");
            boolean directed = edgeDirectedValue == null ? graphDirected
                    : !("0".equals(edgeDirectedValue)
                            || "false".equalsIgnoreCase(edgeDirectedValue));
            edges.add(new TopologyEdge(requireVertex(vertexIndex, source),
                    requireVertex(vertexIndex, target), parseCapacity(capacity),
                    directed));
        }
        return finish(ids, labels, edges);
    }

    private ImportedTopology finish(List<String> ids, List<String> labels,
            List<TopologyEdge> edges) throws IOException {
        if (ids.size() < 2) {
            throw new IOException("Topology must contain at least two nodes.");
        }
        if (edges.isEmpty()) {
            throw new IOException("Topology contains no edges.");
        }
        // A self-loop cannot help route flow from source to sink.
        edges.removeIf(edge -> edge.from == edge.to);
        return new ImportedTopology(ids, labels, edges);
    }

    private void addNode(String id, String label, List<String> ids,
            List<String> labels, Map<String, Integer> vertexIndex)
            throws IOException {
        if (vertexIndex.containsKey(id)) {
            throw new IOException("Duplicate node identifier: " + id);
        }
        vertexIndex.put(id, ids.size());
        ids.add(id);
        labels.add(label == null || label.isBlank() ? id : label);
    }

    private int requireVertex(Map<String, Integer> vertexIndex, String id)
            throws IOException {
        Integer index = vertexIndex.get(id);
        if (index == null) {
            throw new IOException("Edge refers to unknown node: " + id);
        }
        return index;
    }

    private String findData(Element element, Map<String, String> keyNames,
            String... acceptedNames) {
        NodeList data = element.getElementsByTagNameNS("*", "data");
        for (int i = 0; i < data.getLength(); i++) {
            Element item = (Element) data.item(i);
            String name = keyNames.get(item.getAttribute("key"));
            if (isAccepted(name, acceptedNames)) {
                return item.getTextContent().trim();
            }
        }
        return null;
    }

    private boolean isAccepted(String name, String... acceptedNames) {
        if (name == null) {
            return false;
        }
        for (String accepted : acceptedNames) {
            if (accepted.equalsIgnoreCase(name)) {
                return true;
            }
        }
        return false;
    }

    private String requiredAttribute(Element element, String attribute)
            throws IOException {
        String value = element.getAttribute(attribute);
        if (value == null || value.isBlank()) {
            throw new IOException("GraphML element is missing " + attribute + ".");
        }
        return value;
    }

    private String field(String block, String key) {
        Matcher matcher = FIELD.matcher(block);
        while (matcher.find()) {
            if (key.equalsIgnoreCase(matcher.group(1))) {
                return unquote(matcher.group(2));
            }
        }
        return null;
    }

    private String unquote(String value) {
        if (value.length() >= 2 && value.startsWith("\"")
                && value.endsWith("\"")) {
            return value.substring(1, value.length() - 1)
                    .replace("\\\"", "\"").replace("\\\\", "\\");
        }
        return value;
    }

    private int matchingBracket(String text, int openBracket) {
        int depth = 0;
        boolean inQuote = false;
        boolean escaped = false;
        for (int i = openBracket; i < text.length(); i++) {
            char c = text.charAt(i);
            if (escaped) {
                escaped = false;
                continue;
            }
            if (inQuote && c == '\\') {
                escaped = true;
                continue;
            }
            if (c == '"') {
                inQuote = !inQuote;
            } else if (!inQuote && c == '[') {
                depth++;
            } else if (!inQuote && c == ']' && --depth == 0) {
                return i;
            }
        }
        return -1;
    }

    private int parseCapacity(String value) throws IOException {
        if (value == null || value.isBlank()) {
            return -1;
        }
        try {
            double capacity = Double.parseDouble(value);
            if (!Double.isFinite(capacity) || capacity <= 0
                    || capacity > Integer.MAX_VALUE) {
                throw new IOException("Capacity must be a positive number: " + value);
            }
            return (int) Math.round(capacity);
        } catch (NumberFormatException e) {
            throw new IOException("Invalid capacity value: " + value, e);
        }
    }

    private String firstNonEmpty(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private static class TopologyEdge {
        private final int from;
        private final int to;
        private int capacity;
        private final boolean directed;

        TopologyEdge(int from, int to, int capacity, boolean directed) {
            this.from = from;
            this.to = to;
            this.capacity = capacity;
            this.directed = directed;
        }
    }

    public static class ImportedTopology {
        private final List<String> ids;
        private final List<String> labels;
        private final List<TopologyEdge> edges;

        ImportedTopology(List<String> ids, List<String> labels,
                List<TopologyEdge> edges) {
            this.ids = ids;
            this.labels = labels;
            this.edges = edges;
        }

        public int getVertexCount() {
            return ids.size();
        }

        public int getEdgeCount() {
            return edges.size();
        }

        public boolean needsDefaultCapacity() {
            for (TopologyEdge edge : edges) {
                if (edge.capacity < 0) {
                    return true;
                }
            }
            return false;
        }

        public void displayVertices() {
            System.out.println("Imported node mapping:");
            for (int i = 0; i < ids.size(); i++) {
                System.out.println(i + " = " + labels.get(i)
                        + " (file ID: " + ids.get(i) + ")");
            }
        }

        public Graph createGraph(int source, int destination,
                boolean treatAsUndirected) {
            return createGraph(source, destination, treatAsUndirected);
        }

        public Graph createGraph(int source, int destination,
                int defaultCapacity, boolean treatAsUndirected) {
            Graph graph = new Graph(ids.size());
            graph.source = source;
            graph.destination = destination;
            for (TopologyEdge edge : edges) {
                int capacity = edge.capacity < 0
                        ? defaultCapacity : edge.capacity;
                graph.addEdge(edge.from, edge.to, capacity);
                if (treatAsUndirected || !edge.directed) {
                    graph.addEdge(edge.to, edge.from, capacity);
                }
            }
            return graph;
        }
    }
}
