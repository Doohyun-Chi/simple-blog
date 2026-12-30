package com.simpleblog.dto;

import java.util.List;

/** The addresses to invite, as in be/apispec.yaml: 1 to 20 entries, counted before duplicates are removed. */
public record CircleInvitationInput(List<String> emails) {
}
