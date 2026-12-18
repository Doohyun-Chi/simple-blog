package com.simpleblog.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.simpleblog.entity.MenuType;

/**
 * One resolved entry of the header menu, see be/apispec.yaml {@code MenuItem}. The fields of the other types are null and so
 * left out of the JSON, and {@code always} is either true or null.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record MenuItem(String icon, String label, MenuType type, String uri, String slug, List<MenuItem> collection, Boolean always) {
}
