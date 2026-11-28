package com.simpleblog.component;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import com.simpleblog.exception.InvalidMediaException;
import org.springframework.web.util.HtmlUtils;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

/**
 * The simplified XML of a draw.io diagram for an AI reader, kept beside the source as {@code .drawio.ai}. Per page it has
 * the nodes, with their shape and the container they are in, and then the edges, with the nodes they join; positions,
 * sizes and styles are left out. A label is the text of its element, plain: an HTML label loses its tags, and a line
 * break becomes a new line.
 *
 * <pre>{@code
 * <drawio-ai>
 *   <page name="Page-1">
 *     <node id="2" shape="ellipse">Client</node>
 *     <node id="3" shape="rectangle" in="7">API</node>
 *     <edge id="5" from="2" to="3">HTTPS</edge>
 *   </page>
 * </drawio-ai>
 * }</pre>
 */
public final class DrawioAiXml {

	private static final String DEFAULT_SHAPE = "rectangle";

	/** What ends a line in an HTML label. */
	private static final Pattern LINE_BREAK = Pattern.compile("(?i)<br\\s*/?>|</(div|p|li)>");

	private static final Pattern TAG = Pattern.compile("<[^>]*>");

	private DrawioAiXml() {
	}

	/** The simplified XML of an uncompressed draw.io file (an {@code mxfile} element); anything else is refused. */
	public static String of(String source) {
		Element mxfile = parse(source).getDocumentElement();
		if (!"mxfile".equals(mxfile.getTagName())) {
			throw invalid();
		}
		Document simplified = newBuilder().newDocument();
		Element root = simplified.createElement("drawio-ai");
		simplified.appendChild(root);
		childrenOf(mxfile, "diagram").forEach((diagram) -> root.appendChild(pageOf(simplified, diagram)));
		return textOf(simplified);
	}

	private static Element pageOf(Document simplified, Element diagram) {
		Element page = simplified.createElement("page");
		page.setAttribute("name", diagram.getAttribute("name"));
		List<Cell> cells = cellsOf(diagram);
		Map<String, Cell> byId = cells.stream().collect(Collectors.toMap(Cell::id, Function.identity(), (first, next) -> first,
				LinkedHashMap::new));
		Map<String, List<String>> edgeLabels = edgeLabelsOf(cells, byId);
		cells.stream().filter((cell) -> cell.vertex() && !isEdge(byId.get(cell.parent())))
			.forEach((cell) -> page.appendChild(nodeOf(simplified, cell, byId)));
		cells.stream().filter(Cell::edge).forEach((cell) -> page.appendChild(edgeOf(simplified, cell, edgeLabels)));
		return page;
	}

	/** The cells of a page: an {@code mxCell}, or an {@code object} or {@code UserObject} that wraps one and holds its id and label. */
	private static List<Cell> cellsOf(Element diagram) {
		Element root = childrenOf(childOf(diagram, "mxGraphModel"), "root").stream().findFirst().orElseThrow(DrawioAiXml::invalid);
		return childrenOf(root, null).stream().map(DrawioAiXml::cellOf).flatMap(Optional::stream).toList();
	}

	private static Optional<Cell> cellOf(Element element) {
		if ("mxCell".equals(element.getTagName())) {
			return Optional.of(Cell.of(element, element.getAttribute("id"), element.getAttribute("value")));
		}
		return childrenOf(element, "mxCell").stream().findFirst()
			.map((cell) -> Cell.of(cell, element.getAttribute("id"), element.getAttribute("label")));
	}

	/** The labels of edges kept as cells of their own, by the edge they belong to. */
	private static Map<String, List<String>> edgeLabelsOf(List<Cell> cells, Map<String, Cell> byId) {
		return cells.stream().filter((cell) -> cell.vertex() && isEdge(byId.get(cell.parent())) && !cell.label().isEmpty())
			.collect(Collectors.groupingBy(Cell::parent, Collectors.mapping(Cell::label, Collectors.toList())));
	}

	private static boolean isEdge(Cell cell) {
		return cell != null && cell.edge();
	}

	private static Element nodeOf(Document simplified, Cell cell, Map<String, Cell> byId) {
		Element node = simplified.createElement("node");
		node.setAttribute("id", cell.id());
		node.setAttribute("shape", shapeOf(cell.style()));
		Cell parent = byId.get(cell.parent());
		if (parent != null && parent.vertex()) {
			node.setAttribute("in", parent.id());
		}
		node.setTextContent(cell.label());
		return node;
	}

	private static Element edgeOf(Document simplified, Cell cell, Map<String, List<String>> edgeLabels) {
		Element edge = simplified.createElement("edge");
		edge.setAttribute("id", cell.id());
		attributeIfAny(edge, "from", cell.source());
		attributeIfAny(edge, "to", cell.target());
		List<String> labels = new ArrayList<>();
		if (!cell.label().isEmpty()) {
			labels.add(cell.label());
		}
		labels.addAll(edgeLabels.getOrDefault(cell.id(), List.of()));
		edge.setTextContent(String.join(" / ", labels));
		return edge;
	}

	private static void attributeIfAny(Element element, String name, String value) {
		if (!value.isEmpty()) {
			element.setAttribute(name, value);
		}
	}

	/** The shape a style names: its {@code shape=}, else its first plain word such as ellipse or swimlane, else a rectangle. */
	static String shapeOf(String style) {
		String[] parts = style.split(";");
		for (String part : parts) {
			if (part.startsWith("shape=")) {
				return part.substring("shape=".length());
			}
		}
		return parts[0].isEmpty() || parts[0].contains("=") ? DEFAULT_SHAPE : parts[0];
	}

	/** The text of a label: an HTML one (style html=1) loses its tags and entities, and its line breaks become new lines. */
	static String plainTextOf(String label, String style) {
		if (!(";" + style).contains(";html=1")) {
			return label.strip();
		}
		String text = HtmlUtils.htmlUnescape(TAG.matcher(LINE_BREAK.matcher(label).replaceAll("\n")).replaceAll(""));
		return text.replace(' ', ' ').lines().map(String::strip).filter((line) -> !line.isEmpty())
			.collect(Collectors.joining("\n"));
	}

	private static Element childOf(Element parent, String name) {
		return childrenOf(parent, name).stream().findFirst().orElseThrow(DrawioAiXml::invalid);
	}

	/** The child elements of a node, only those with this tag name unless it is null. */
	private static List<Element> childrenOf(Element parent, String name) {
		List<Element> children = new ArrayList<>();
		for (Node child = parent.getFirstChild(); child != null; child = child.getNextSibling()) {
			if (child instanceof Element element && (name == null || name.equals(element.getTagName()))) {
				children.add(element);
			}
		}
		return children;
	}

	private static Document parse(String source) {
		try {
			return newBuilder().parse(new InputSource(new StringReader(source)));
		}
		catch (SAXException | IOException ex) {
			throw invalid();
		}
	}

	/** A parser that reads no DOCTYPE, so no external entity or entity expansion can be smuggled in. */
	private static DocumentBuilder newBuilder() {
		try {
			DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
			factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
			factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
			factory.setXIncludeAware(false);
			factory.setExpandEntityReferences(false);
			return factory.newDocumentBuilder();
		}
		catch (ParserConfigurationException ex) {
			throw new IllegalStateException("No XML parser that refuses a DOCTYPE", ex);
		}
	}

	private static String textOf(Document document) {
		try {
			Transformer transformer = TransformerFactory.newInstance().newTransformer();
			transformer.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "yes");
			transformer.setOutputProperty(OutputKeys.INDENT, "yes");
			transformer.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2");
			StringWriter text = new StringWriter();
			transformer.transform(new DOMSource(document), new StreamResult(text));
			return text.toString();
		}
		catch (TransformerException ex) {
			throw new IllegalStateException("Failed to write the simplified diagram", ex);
		}
	}

	private static InvalidMediaException invalid() {
		return new InvalidMediaException("A drawio source must be an uncompressed draw.io file (an mxfile element)");
	}

	/** One cell of a page as far as the simplified XML needs it; absent attributes are empty. */
	private record Cell(String id, String label, String style, boolean vertex, boolean edge, String parent, String source,
			String target) {

		static Cell of(Element cell, String id, String label) {
			String style = cell.getAttribute("style");
			return new Cell(id, plainTextOf(label, style), style, "1".equals(cell.getAttribute("vertex")), "1".equals(cell.getAttribute("edge")),
					cell.getAttribute("parent"), cell.getAttribute("source"), cell.getAttribute("target"));
		}

	}

}
