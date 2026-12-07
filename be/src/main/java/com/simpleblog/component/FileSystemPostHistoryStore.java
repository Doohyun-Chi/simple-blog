package com.simpleblog.component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import com.simpleblog.dto.PostBackup;
import com.simpleblog.dto.PostHistoryEntry;
import com.simpleblog.dto.PostHistoryVersion;
import com.simpleblog.entity.PostStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.FileSystemUtils;
import tools.jackson.databind.ObjectMapper;

/**
 * Keeps the backups as files: {@code {directory}/{postId}/{version}-{status}.json}, the status as its code. A backup is written
 * to a temporary file in the directory of the post and then moved, so a half written file is never read. The list is made from
 * the names and the timestamps of the files, no file is opened, and the time of a version is the timestamp of its file.
 */
@Component
public class FileSystemPostHistoryStore implements PostHistoryStore {

	private static final Pattern FILE_NAME = Pattern.compile("(\\d+)-([a-z]+)\\.json");

	private final Path directory;

	private final ObjectMapper mapper;

	private final Clock clock;

	public FileSystemPostHistoryStore(@Value("${simpleblog.history.directory:./history}") String directory, ObjectMapper mapper,
			Clock clock) {
		this.directory = Path.of(directory).toAbsolutePath().normalize();
		this.mapper = mapper;
		this.clock = clock;
	}

	@Override
	public boolean saveIfAbsent(long postId, PostBackup backup) {
		Path folder = folderOf(postId);
		if (fileOf(folder, backup.version()).isPresent()) {
			return false;
		}
		write(folder, backup);
		return true;
	}

	@Override
	public List<PostHistoryEntry> listOfVersions(long postId) {
		Path folder = folderOf(postId);
		if (!Files.isDirectory(folder)) {
			return List.of();
		}
		try (Stream<Path> files = Files.list(folder)) {
			return files.map(this::entryOf)
				.flatMap(Optional::stream)
				.sorted(Comparator.comparingLong(PostHistoryEntry::version).reversed())
				.toList();
		}
		catch (IOException ex) {
			throw new UncheckedIOException("Failed to list the history of post " + postId, ex);
		}
	}

	@Override
	public Optional<PostHistoryVersion> read(long postId, long version) {
		return fileOf(folderOf(postId), version).map((file) -> PostHistoryVersion.of(this.mapper.readValue(file.toFile(), PostBackup.class),
				savedOf(file)));
	}

	@Override
	public void removeAll(long postId) {
		try {
			FileSystemUtils.deleteRecursively(folderOf(postId));
		}
		catch (IOException ex) {
			throw new UncheckedIOException("Failed to remove the history of post " + postId, ex);
		}
	}

	private Path folderOf(long postId) {
		return this.directory.resolve(Long.toString(postId));
	}

	/** The file of this version, whatever its status; empty when the post has none. */
	private Optional<Path> fileOf(Path folder, long version) {
		if (!Files.isDirectory(folder)) {
			return Optional.empty();
		}
		try (DirectoryStream<Path> found = Files.newDirectoryStream(folder, version + "-*.json")) {
			Iterator<Path> files = found.iterator();
			return files.hasNext() ? Optional.of(files.next()) : Optional.empty();
		}
		catch (IOException ex) {
			throw new UncheckedIOException("Failed to look for version " + version + " in " + folder, ex);
		}
	}

	private void write(Path folder, PostBackup backup) {
		try {
			Files.createDirectories(folder);
			Path temporary = Files.createTempFile(folder, "backup-", ".tmp");
			try {
				Files.write(temporary, this.mapper.writeValueAsBytes(backup));
				Files.move(temporary, folder.resolve(backup.version() + "-" + backup.status().code() + ".json"),
						StandardCopyOption.ATOMIC_MOVE);
			}
			finally {
				Files.deleteIfExists(temporary);
			}
		}
		catch (IOException ex) {
			throw new UncheckedIOException("Failed to keep version " + backup.version() + " in " + folder, ex);
		}
	}

	/** The version and the status of a file by its name and the time of its timestamp; a file that is no backup, such as a temporary one, is none. */
	private Optional<PostHistoryEntry> entryOf(Path file) {
		Matcher name = FILE_NAME.matcher(file.getFileName().toString());
		return name.matches()
				? Optional.of(new PostHistoryEntry(Long.parseLong(name.group(1)), PostStatus.of(name.group(2)), savedOf(file)))
				: Optional.empty();
	}

	private LocalDateTime savedOf(Path file) {
		try {
			return LocalDateTime.ofInstant(Files.getLastModifiedTime(file).toInstant(), this.clock.getZone()).truncatedTo(ChronoUnit.SECONDS);
		}
		catch (IOException ex) {
			throw new UncheckedIOException("Failed to read the time of " + file, ex);
		}
	}

}
