package com.simpleblog;

/**
 * The inline posts of the circle post tests, on top of {@link CircleFixtures}. Post 10 is a draft post of user 102 (an EDITOR with
 * PUBLISH), 11 a published post of 102, 12 a draft page of 102, 13 a draft post of the Captain 101, 14 a draft post of the Crew reader
 * 103 (no PUBLISH), and 15 a draft post of the outsider 104. Circle 2, {@code team-beta}, has 102 as an EDITOR and 101 as Captain.
 */
final class CirclePostFixtures {

	static final String SQL = """
			insert into tb_post (ID, TITLE, CONTENT, SLUG, TYPE, STATUS, AUTHOR_ID, CREATED_DATETIME, MODIFIED_DATETIME) values
			(10, 'Draft of the editor', 'body 10', 'draft-of-editor', 'post', 'draft', 102, '2026-12-02 00:00:00', '2026-12-02 00:00:00'),
			(11, 'Published of the editor', 'body 11', 'published-of-editor', 'post', 'publish', 102, '2026-12-03 00:00:00',
				'2026-12-03 00:00:00'),
			(12, 'Draft page of the editor', 'body 12', 'draft-page-of-editor', 'page', 'draft', 102, '2026-12-02 00:00:00',
				'2026-12-02 00:00:00'),
			(13, 'Draft of the captain', 'body 13', 'draft-of-captain', 'post', 'draft', 101, '2026-12-02 00:00:00',
				'2026-12-02 00:00:00'),
			(14, 'Draft of the reader', 'body 14', 'draft-of-reader', 'post', 'draft', 103, '2026-12-02 00:00:00',
				'2026-12-02 00:00:00'),
			(15, 'Draft of the outsider', 'body 15', 'draft-of-outsider', 'post', 'draft', 104, '2026-12-02 00:00:00',
				'2026-12-02 00:00:00');
			insert into tb_circle (ID, SLUG, NAME, DESCRIPTION, ALLOW_COEDIT, CREATED_DATE) values
			(2, 'team-beta', 'Team Beta', 'the second team', false, '2026-12-01 00:00:00');
			insert into tb_circle_member (ID, CIRCLE_ID, USER_ID, ROLE, PERMISSION_GROUP, PERMISSIONS, JOINED_DATE) values
			(4, 2, 101, 'CAPTAIN', 'ALL', '', '2026-12-01 00:00:00'),
			(5, 2, 102, 'CREW', 'EDITOR', '', '2026-12-02 00:00:00');
			""";

	private CirclePostFixtures() {
	}

}
