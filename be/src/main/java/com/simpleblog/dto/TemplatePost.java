package com.simpleblog.dto;

import java.util.List;

import com.simpleblog.entity.IntegrationType;

/**
 * A template copied for a new post, as in be/apispec.yaml: the content showing the copied images, the hash tags as stored (empty
 * when there are none), the slugs of the media items made for it, and the integrations of the template, which the writer's post
 * gets when it is saved.
 */
public record TemplatePost(String content, String hashTags, List<String> medias, List<IntegrationType> integrations) {
}
