package com.simpleblog.component;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.stream.Stream;

import com.simpleblog.dto.PostBackup;
import com.simpleblog.dto.PostHistoryEntry;
import com.simpleblog.entity.PostSource;
import com.simpleblog.entity.PostStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;

/** The backups as files under {postId}/{version}-{status}.json: what is written, what the list reads, and what is left alone. */
class FileSystemPostHistoryStoreTests {

	private static final Clock SEOUL = Clock.system(ZoneId.of("Asia/Seoul"));

	private static final String CONTENT = "<!-- wp:paragraph --><p>한글 \"따옴표\" & \\ 줄\n바꿈 😀</p>";

	@TempDir
	Path directory;

	private FileSystemPostHistoryStore store;

	@BeforeEach
	void openTheStore() {
		this.store = new FileSystemPostHistoryStore(this.directory.toString(), JsonMapper.builder().build(), SEOUL);
	}

	private static PostBackup backup(long version, PostStatus status) {
		return new PostBackup(version, status, "제목", "slug", "a,b", CONTENT, Instant.parse("2026-12-08T01:36:20Z"), PostSource.EDITOR, null);
	}

	private List<String> namesIn(long postId) throws IOException {
		try (Stream<Path> files = Files.list(this.directory.resolve(Long.toString(postId)))) {
			return files.map((file) -> file.getFileName().toString()).sorted().toList();
		}
	}

	@Test
	void writesTheVersionAndTheStatusInTheNameAndTheContentAsItIsInUtf8() throws IOException {
		assertThat(this.store.saveIfAbsent(7, backup(3, PostStatus.PUBLISH))).isTrue();
		assertThat(namesIn(7)).containsExactly("3-publish.json");
		String json = Files.readString(this.directory.resolve("7/3-publish.json"), StandardCharsets.UTF_8);
		assertThat(json).contains("\"title\":\"제목\"")
			.contains("\"status\":\"publish\"")
			.contains("\"modifiedAt\":\"2026-12-08T01:36:20Z\"")
			.contains("\"modifiedSource\":\"editor\"")
			.contains("한글")
			.contains("😀");
		assertThat(this.store.read(7, 3)).get().extracting("content", "hashTags", "slug").containsExactly(CONTENT, "a,b", "slug");
	}

	@Test
	void leavesNoTemporaryFileBehind() throws IOException {
		this.store.saveIfAbsent(7, backup(0, PostStatus.DRAFT));
		this.store.saveIfAbsent(7, backup(1, PostStatus.DRAFT));
		assertThat(namesIn(7)).containsExactly("0-draft.json", "1-draft.json");
	}

	@Test
	void doesNotWriteAVersionTwiceWhateverItsStatus() throws IOException {
		this.store.saveIfAbsent(7, backup(3, PostStatus.DRAFT));
		Path file = this.directory.resolve("7/3-draft.json");
		Files.setLastModifiedTime(file, FileTime.from(Instant.parse("2020-01-01T00:00:00Z")));
		assertThat(this.store.saveIfAbsent(7, backup(3, PostStatus.DRAFT))).isFalse();
		assertThat(this.store.saveIfAbsent(7, backup(3, PostStatus.PUBLISH))).isFalse();
		assertThat(namesIn(7)).containsExactly("3-draft.json");
		assertThat(Files.getLastModifiedTime(file).toInstant()).isEqualTo(Instant.parse("2020-01-01T00:00:00Z"));
	}

	@Test
	void listsTheHighestVersionFirstWithTheStatusOfTheNameAndTheTimeOfTheFile() throws IOException {
		this.store.saveIfAbsent(7, backup(2, PostStatus.DRAFT));
		this.store.saveIfAbsent(7, backup(10, PostStatus.PUBLISH));
		this.store.saveIfAbsent(7, backup(9, PostStatus.PRIVATE));
		Files.writeString(this.directory.resolve("7/notes.txt"), "not a backup");
		Files.setLastModifiedTime(this.directory.resolve("7/10-publish.json"), FileTime.from(Instant.parse("2026-12-07T12:34:56.789Z")));
		assertThat(this.store.listOfVersions(7)).extracting(PostHistoryEntry::version, PostHistoryEntry::status)
			.containsExactly(tuple(10L, PostStatus.PUBLISH), tuple(9L, PostStatus.PRIVATE),
					tuple(2L, PostStatus.DRAFT));
		assertThat(this.store.listOfVersions(7).get(0).saved()).isEqualTo(LocalDateTime.of(2026, 12, 7, 21, 34, 56));
	}

	@Test
	void answersNothingForAPostWithoutHistoryOrAVersionItDoesNotHave() {
		this.store.saveIfAbsent(7, backup(1, PostStatus.DRAFT));
		assertThat(this.store.listOfVersions(8)).isEmpty();
		assertThat(this.store.read(8, 1)).isEmpty();
		assertThat(this.store.read(7, 2)).isEmpty();
		assertThat(this.store.read(7, 11)).isEmpty();
	}

	@Test
	void removesTheWholeHistoryOfAPostAndOnlyThat() {
		this.store.saveIfAbsent(7, backup(0, PostStatus.DRAFT));
		this.store.saveIfAbsent(7, backup(1, PostStatus.PUBLISH));
		this.store.saveIfAbsent(8, backup(0, PostStatus.DRAFT));
		this.store.removeAll(7);
		this.store.removeAll(9);
		assertThat(this.store.listOfVersions(7)).isEmpty();
		assertThat(this.store.listOfVersions(8)).hasSize(1);
	}

}
