package com.simpleblog.dto;

import java.util.List;

/** The answer of {@code GET /public/api/v1/templates}: the requester's own templates, then the published ones of others. */
public record TemplateList(List<TemplateSummary> templates) {
}
