package com.simpleblog.dto;

import java.util.List;

/** The answer of {@code GET /public/api/v1/menus}. */
public record MenuList(List<MenuItem> menus) {
}
