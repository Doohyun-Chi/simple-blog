package com.simpleblog.dto;

/** A hash tag of the tag cloud as in be/apispec.yaml: the word as it was first saved and the number of posts that carry it. */
public record Hashtag(String word, int count) {
}
