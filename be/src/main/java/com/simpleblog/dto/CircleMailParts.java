package com.simpleblog.dto;

/** A circle mail as it is sent: the subject, the plain text part and the HTML part. */
public record CircleMailParts(String subject, String text, String html) {
}
