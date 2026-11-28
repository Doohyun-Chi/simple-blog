package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.simpleblog.component.DrawioAiXml;
import com.simpleblog.exception.InvalidMediaException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** The simplified XML that an AI reader gets of a draw.io diagram. */
class DrawioAiXmlTests {

	/** A diagram as draw.io saves it uncompressed: two layer cells, a container, a wrapped cell, an edge with a label cell. */
	private static final String DIAGRAM = """
			<mxfile host="embed.diagrams.net">
			  <diagram id="d1" name="흐름">
			    <mxGraphModel dx="800" dy="600" grid="1">
			      <root>
			        <mxCell id="0"/>
			        <mxCell id="1" parent="0"/>
			        <mxCell id="2" value="&lt;b&gt;Client&lt;/b&gt;&lt;br&gt;App&amp;nbsp;1" style="ellipse;html=1;"
			          vertex="1" parent="1">
			          <mxGeometry x="40" y="40" width="120" height="60" as="geometry"/>
			        </mxCell>
			        <mxCell id="7" value="Backend" style="swimlane;html=1;" vertex="1" parent="1">
			          <mxGeometry x="240" y="20" width="200" height="200" as="geometry"/>
			        </mxCell>
			        <UserObject label="API" link="https://example.com" id="3">
			          <mxCell style="shape=cylinder3;html=1;" vertex="1" parent="7">
			            <mxGeometry x="40" y="40" width="120" height="60" as="geometry"/>
			          </mxCell>
			        </UserObject>
			        <mxCell id="4" value="a &lt; b" style="text;" vertex="1" parent="1">
			          <mxGeometry x="40" y="160" width="60" height="20" as="geometry"/>
			        </mxCell>
			        <mxCell id="5" value="" style="edgeStyle=orthogonalEdgeStyle;html=1;" edge="1" parent="1" source="2" target="3">
			          <mxGeometry relative="1" as="geometry"/>
			        </mxCell>
			        <mxCell id="6" value="HTTPS" style="edgeLabel;html=1;" vertex="1" connectable="0" parent="5">
			          <mxGeometry relative="1" as="geometry"/>
			        </mxCell>
			        <mxCell id="8" value="loose end" style="endArrow=classic;" edge="1" parent="1" source="3">
			          <mxGeometry relative="1" as="geometry"/>
			        </mxCell>
			      </root>
			    </mxGraphModel>
			  </diagram>
			  <diagram id="d2" name="Empty">
			    <mxGraphModel><root><mxCell id="0"/><mxCell id="1" parent="0"/></root></mxGraphModel>
			  </diagram>
			</mxfile>
			""";

	@Test
	void keepsTheNodesAndEdgesWithTheirLabelsAndLeavesTheLayoutOut() {
		assertThat(DrawioAiXml.of(DIAGRAM).replace("\r\n", "\n")).isEqualTo("""
				<drawio-ai>
				  <page name="흐름">
				    <node id="2" shape="ellipse">Client
				App 1</node>
				    <node id="7" shape="swimlane">Backend</node>
				    <node id="3" in="7" shape="cylinder3">API</node>
				    <node id="4" shape="text">a &lt; b</node>
				    <edge from="2" id="5" to="3">HTTPS</edge>
				    <edge from="3" id="8">loose end</edge>
				  </page>
				  <page name="Empty"/>
				</drawio-ai>
				""");
	}

	@ParameterizedTest
	@ValueSource(strings = { "not xml", "<mxGraphModel><root/></mxGraphModel>", "<mxfile><diagram name=\"p\">7ZZNb9swDIZ/</diagram></mxfile>",
			"<!DOCTYPE mxfile [<!ENTITY x SYSTEM \"file:///etc/passwd\">]><mxfile>&x;</mxfile>" })
	void refusesWhatIsNotAnUncompressedDrawioFile(String source) {
		assertThatThrownBy(() -> DrawioAiXml.of(source)).isInstanceOf(InvalidMediaException.class);
	}

}
