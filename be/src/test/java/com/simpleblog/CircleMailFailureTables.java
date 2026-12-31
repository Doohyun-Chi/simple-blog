package com.simpleblog;

/** Clears the tables that the circle invitation tests write, so each test starts from the fixture only. */
final class CircleMailFailureTables {

	static final String CLEAN = """
			delete from tb_circle_invitation;
			delete from tb_circle_member;
			delete from tb_circle;
			delete from tb_user_setting;
			delete from tb_user;
			""";

	private CircleMailFailureTables() {
	}

}
