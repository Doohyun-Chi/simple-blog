package com.simpleblog.component;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.UnaryOperator;

import com.simpleblog.entity.Media;
import com.simpleblog.entity.MediaProvider;
import com.simpleblog.entity.SourceType;
import com.simpleblog.repository.MediaRepository;
import org.springframework.stereotype.Component;

/**
 * Copies the images a content shows by their file URL, so a template and the posts made from it never share one: editing or
 * deleting the image of one leaves the other as it is. Each copy is a content image of the requester, its file and, for a
 * diagram, its source and simplified source copied beside it. Videos and anything else in the content are left as they are.
 * Run it in a transaction: the copied files are removed if it rolls back.
 */
@Component
public class MediaCopier {

	private final MediaRepository mediaRepository;

	private final MediaStorage storage;

	private final MediaUsage mediaUsage;

	private final MediaSlug mediaSlug;

	private final Clock clock;

	public MediaCopier(MediaRepository mediaRepository, MediaStorage storage, MediaUsage mediaUsage, MediaSlug mediaSlug, Clock clock) {
		this.mediaRepository = mediaRepository;
		this.storage = storage;
		this.mediaUsage = mediaUsage;
		this.mediaSlug = mediaSlug;
		this.clock = clock;
	}

	/** The content showing copies of its images, named by {@code naming} from each original slug, and the slugs of the copies. */
	public CopiedContent copy(String content, long ownerId, UnaryOperator<String> naming) {
		String copied = content;
		List<String> slugs = new ArrayList<>();
		for (String slug : this.mediaUsage.listOfSlugs(content)) {
			Optional<Media> image = this.mediaRepository.findBySlug(slug).filter(Media::storesFile);
			if (image.isPresent()) {
				String newSlug = copyOf(image.get(), ownerId, naming.apply(slug));
				copied = this.mediaUsage.replaced(copied, slug, newSlug);
				slugs.add(newSlug);
			}
		}
		return new CopiedContent(copied, List.copyOf(slugs));
	}

	/** Saves a copy of the image under the slug, or under it with a suffix when it is taken, and answers the slug saved. */
	private String copyOf(Media image, long ownerId, String slug) {
		String free = this.mediaRepository.findBySlug(slug).isPresent() ? this.mediaSlug.suffixed(slug) : slug;
		String stored = copyFiles(image.location(), image.sourceType());
		LocalDateTime now = LocalDateTime.now(this.clock.withZone(ZoneOffset.UTC));
		this.mediaRepository.save(Media.storedImage(free, MediaProvider.CONTENT, image.mimeType(), stored, image.sourceType(), now, ownerId));
		return free;
	}

	/** Copies the file of an image and, when it has a source, the source and its simplified form; answers the new stored name. */
	private String copyFiles(String location, SourceType sourceType) {
		String stored = this.storage.copy(location);
		this.storage.removeOnRollback(stored);
		if (sourceType != null) {
			for (String extension : List.of(sourceType.extension(), sourceType.simplifiedExtension())) {
				this.storage.copyBeside(location, stored, extension);
				this.storage.removeOnRollback(MediaStorage.besideName(stored, extension));
			}
		}
		return stored;
	}

	/** A content showing copied images, and the slugs of the copies in the order they first appear. */
	public record CopiedContent(String content, List<String> slugs) {
	}

}
