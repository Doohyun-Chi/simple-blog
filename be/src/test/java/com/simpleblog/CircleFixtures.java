package com.simpleblog;

/**
 * The inline fixture of the circle tests. Users: 101 is the Captain of circle 1, 102 a Crew member with the EDITOR group and the
 * ADD permission, 103 a Crew member with READER and no extra permission, 104 an outsider, 105 a user whose nick contains "chi",
 * and 106 a user without a nick name. The circle is {@code team-alpha}.
 */
final class CircleFixtures {

	static final String SQL = """
			insert into tb_user (ID, EMAIL, PROVIDER, REGISTERED_DATE) values
			(101, 'captain@example.com', 'google', '2026-12-01 00:00:00'),
			(102, 'editor@example.com', 'google', '2026-12-01 00:00:00'),
			(103, 'reader@example.com', 'google', '2026-12-01 00:00:00'),
			(104, 'outsider@example.com', 'google', '2026-12-01 00:00:00'),
			(105, 'newbie@example.com', 'google', '2026-12-01 00:00:00'),
			(106, 'nonick@example.com', 'google', '2026-12-01 00:00:00');
			insert into tb_user_setting (USER_ID, NICK, IDLE_INTERVAL) values
			(101, 'Chi', 5), (102, 'Editor Kim', 5), (103, 'Reader Lee', 5), (104, 'Outsider', 5), (105, 'chiper', 5),
			(106, null, 5);
			insert into tb_circle (ID, SLUG, NAME, DESCRIPTION, ALLOW_COEDIT, CREATED_DATE) values
			(1, 'team-alpha', 'Team Alpha', 'the first team', false, '2026-12-01 00:00:00');
			insert into tb_circle_member (ID, CIRCLE_ID, USER_ID, ROLE, PERMISSION_GROUP, PERMISSIONS, JOINED_DATE) values
			(1, 1, 101, 'CAPTAIN', 'ALL', '', '2026-12-01 00:00:00'),
			(2, 1, 102, 'CREW', 'EDITOR', 'ADD', '2026-12-02 00:00:00'),
			(3, 1, 103, 'CREW', 'READER', '', '2026-12-03 00:00:00');
			""";

	private CircleFixtures() {
	}

}
