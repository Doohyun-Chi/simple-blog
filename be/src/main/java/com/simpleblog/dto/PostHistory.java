package com.simpleblog.dto;

import java.util.List;

/** The saved versions of a post a requester may see, the highest version first, as be/apispec.yaml's {@code PostHistory}. */
public record PostHistory(List<PostHistoryEntry> versions) {
}
