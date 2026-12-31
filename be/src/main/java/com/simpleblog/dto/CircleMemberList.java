package com.simpleblog.dto;

import java.util.List;

/** The members of a circle, as in be/apispec.yaml ({@code CircleMemberList}). */
public record CircleMemberList(List<CircleMemberInfo> members) {
}
