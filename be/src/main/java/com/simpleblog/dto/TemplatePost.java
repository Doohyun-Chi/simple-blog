package com.simpleblog.dto;

import java.util.List;

/**
 * A template copied for a new post, as in be/apispec.yaml: the content showing the copied images, the hash tags as stored (empty
 * when there are none), and the slugs of the media items made for it.
 */
public record TemplatePost(String content, String hashTags, List<String> medias) {
}
