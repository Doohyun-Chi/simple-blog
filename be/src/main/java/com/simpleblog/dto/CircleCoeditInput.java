package com.simpleblog.dto;

/** The request body of setting the co-editing of a circle post, as in be/apispec.yaml ({@code CircleCoeditInput}). */
public record CircleCoeditInput(Boolean allowCoedit) {
}
