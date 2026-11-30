package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import com.simpleblog.component.MediaCopier;
import com.simpleblog.component.MediaCopier.CopiedContent;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

/** MediaCopier against H2 and a temporary media directory. */
@SpringBootTest
@Transactional
@Sql(statements = """
		insert into tb_media (ID, SLUG, PROVIDER, MIME_TYPE, LOCATION, SOURCE_TYPE, DATE, OWNER_ID) values
		(1, 'diagram', 'content', 'image/png', 'd.png', 'drawio', '2026-11-01 00:00:00', 202),
		(2, 'photo-by-template-adr', 'internal', 'image/jpeg', 'p.jpg', null, '2026-11-01 00:00:00', 101),
		(3, 'photo-in-new-post', 'content', 'image/jpeg', 'taken.jpg', null, '2026-11-01 00:00:00', 101);
		insert into tb_media (ID, SLUG, PROVIDER, MIME_TYPE, LOCATION, THUMBNAIL, DATE, OWNER_ID) values
		(4, 'youtube-x', 'external', 'https://youtu.be/x', 'https://youtu.be/x', 'https://img/x.jpg', '2026-11-01 00:00:00', 101);
		""")
class MediaCopierTests {

	@TempDir
	static Path directory;

	@DynamicPropertySource
	static void storage(DynamicPropertyRegistry registry) {
		registry.add("simpleblog.media.directory", () -> directory.toString());
	}

	@BeforeAll
	static void files() throws IOException {
		Files.writeString(directory.resolve("d.png"), "png");
		Files.writeString(directory.resolve("d.drawio"), "<mxfile/>");
		Files.writeString(directory.resolve("d.drawio.ai"), "<drawio-ai/>");
		Files.writeString(directory.resolve("p.jpg"), "jpg");
	}

	@Autowired
	private MediaCopier copier;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private EntityManager entityManager;

	@Test
	void copiesEachImageWithItsSourceAndShowsTheCopiesInTheContent() throws IOException {
		String content = "![d](/public/api/v1/media/diagram) ![d](https://blog/public/api/v1/media/diagram) "
				+ "/public/api/v1/media/diagram-other [v](/public/api/v1/media/youtube-x) ![x](/public/api/v1/media/unknown)";
		CopiedContent copied = this.copier.copy(content, 101, (slug) -> slug + "-by-template-adr");
		this.entityManager.flush();
		assertThat(copied.slugs()).containsExactly("diagram-by-template-adr");
		assertThat(copied.content()).isEqualTo("![d](/public/api/v1/media/diagram-by-template-adr) "
				+ "![d](https://blog/public/api/v1/media/diagram-by-template-adr) /public/api/v1/media/diagram-other "
				+ "[v](/public/api/v1/media/youtube-x) ![x](/public/api/v1/media/unknown)");
		Map<String, Object> row = this.jdbcTemplate.queryForMap(
				"select PROVIDER, OWNER_ID, SOURCE_TYPE, LOCATION from tb_media where SLUG = 'diagram-by-template-adr'");
		assertThat(row).containsEntry("PROVIDER", "content").containsEntry("OWNER_ID", 101L).containsEntry("SOURCE_TYPE", "drawio");
		String stored = (String) row.get("LOCATION");
		assertThat(stored).isNotEqualTo("d.png").endsWith(".png");
		String base = stored.substring(0, stored.length() - ".png".length());
		assertThat(Files.readString(directory.resolve(stored))).isEqualTo("png");
		assertThat(Files.readString(directory.resolve(base + ".drawio"))).isEqualTo("<mxfile/>");
		assertThat(Files.readString(directory.resolve(base + ".drawio.ai"))).isEqualTo("<drawio-ai/>");
	}

	@Test
	void suffixesTheSlugOfACopyWhenItIsTaken() {
		CopiedContent copied = this.copier.copy("![p](/public/api/v1/media/photo-by-template-adr)", 101, (slug) -> "photo-in-new-post");
		assertThat(copied.slugs()).singleElement().asString().matches("photo-in-new-post-[0-9a-f]{8}");
		assertThat(copied.content()).isEqualTo("![p](/public/api/v1/media/" + copied.slugs().get(0) + ")");
	}

}
