package com.simpleblog.dto;

import java.util.List;

/** The circles a user belongs to, as in be/apispec.yaml ({@code CircleList}). */
public record CircleList(List<CircleInfo> circles) {
}
