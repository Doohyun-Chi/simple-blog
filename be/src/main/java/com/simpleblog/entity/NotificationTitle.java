package com.simpleblog.entity;

/**
 * The fixed title of each sort of notification (architecture-for-notification, ADR #3). The title never holds a post or a circle
 * name; the message says which one. An unread body change alert is found by {@link #POST_BODY_CHANGED}.
 */
public enum NotificationTitle {

	POST_BODY_CHANGED("글 내용이 바뀌었습니다"),
	COMMENT_ADDED("새 댓글이 달렸습니다"),
	REPLY_ADDED("새 답글이 달렸습니다"),
	DECISION_PENDING("승인이 필요한 결정이 올라왔습니다"),
	DECISION_APPROVED("결정이 승인되었습니다"),
	DECISION_REVOKED("결정이 철회되었습니다"),
	ISSUE_RAISED("새 이슈가 올라왔습니다"),
	OPINION_ADDED("새 의견이 올라왔습니다"),
	CIRCLE_INVITED("써클에 초대되었습니다"),
	CIRCLE_ADDED("써클에 추가되었습니다"),
	CIRCLE_MEMBER_JOINED("써클에 새 멤버가 들어왔습니다"),
	CIRCLE_POST_ADDED("써클에 새 글이 올라왔습니다");

	private final String text;

	NotificationTitle(String text) {
		this.text = text;
	}

	public String text() {
		return this.text;
	}

}
