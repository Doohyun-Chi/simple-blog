package com.simpleblog.dto;

import com.simpleblog.entity.UserSetting;

/** A user who can be added to a circle, as in be/apispec.yaml ({@code CircleMemberCandidate}): the id and the nick name only. */
public record CircleMemberCandidate(Long userId, String nickname) {

	public static CircleMemberCandidate from(UserSetting setting) {
		return new CircleMemberCandidate(setting.userId(), setting.nick());
	}

}
