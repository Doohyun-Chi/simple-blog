package com.simpleblog;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;

import com.simpleblog.entity.Post;
import com.simpleblog.entity.PostSource;
import com.simpleblog.entity.PostStatus;
import com.simpleblog.repository.PostRepository;

/** Shared fixtures of the MCP tests: the image and the diagram they show, and a saved post. */
final class McpFixtures {

	static final String DIAGRAM = """
			<mxfile><diagram name="흐름"><mxGraphModel><root>
			<mxCell id="0"/><mxCell id="1" parent="0"/>
			<mxCell id="2" value="Client" vertex="1" parent="1"/><mxCell id="3" value="API" vertex="1" parent="1"/>
			<mxCell id="4" value="HTTPS" edge="1" parent="1" source="2" target="3"/>
			</root></mxGraphModel></diagram></mxfile>""";
	static final byte[] PNG = { (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0 };

	static void savePost(PostRepository postRepository, long authorId, String slug, PostStatus status) {
		Post post = Post.draftOf(authorId, "T " + slug, slug, "body of " + slug, "a,b", PostSource.EDITOR,
				LocalDateTime.of(2026, 11, 1, 0, 0));
		post.moveTo(status, LocalDateTime.of(2026, 11, 1, 0, 0));
		postRepository.save(post);
	}

	private McpFixtures() {
	}

}
