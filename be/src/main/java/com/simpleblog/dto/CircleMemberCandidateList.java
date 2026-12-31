package com.simpleblog.dto;

import java.util.List;

/** The users who match a search for a member, as in be/apispec.yaml ({@code CircleMemberCandidateList}). */
public record CircleMemberCandidateList(List<CircleMemberCandidate> candidates) {
}
