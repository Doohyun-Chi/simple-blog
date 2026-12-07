package com.simpleblog.component;

import java.util.List;
import java.util.Optional;

import com.simpleblog.dto.PostBackup;
import com.simpleblog.dto.PostHistoryEntry;
import com.simpleblog.dto.PostHistoryVersion;

/**
 * Where the backups of the versions of a post are kept, one per version, under the id of the post so that a new slug does not
 * cut the history. The list is made without opening a backup: it knows the version and the status of each from where it is kept,
 * and when it was saved from the store itself.
 */
public interface PostHistoryStore {

	/** Keeps the backup unless one of this version is kept already; answers whether it did. */
	boolean saveIfAbsent(long postId, PostBackup backup);

	/** The kept versions of the post, the highest first; empty when there is none. */
	List<PostHistoryEntry> listOfVersions(long postId);

	/** The backup of this version; empty when there is none. */
	Optional<PostHistoryVersion> read(long postId, long version);

	/** Removes every backup of the post. */
	void removeAll(long postId);

}
