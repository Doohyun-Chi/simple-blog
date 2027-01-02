package com.simpleblog.component;

import com.simpleblog.dto.ChangeActor;
import com.simpleblog.entity.AuthorKind;
import com.simpleblog.entity.Circle;
import com.simpleblog.entity.Post;
import com.simpleblog.repository.UserSettingRepository;
import org.springframework.stereotype.Component;

/**
 * The Markdown of the notifications (architecture-for-notification). Each message is "who: what, where" with a link to the site only,
 * so it needs no particle after the name. Names are escaped by {@link MarkdownText}; no content of a post or a comment is written.
 */
@Component
public class NotificationMessages {

	private static final String UNKNOWN_NAME = "사용자";

	private final UserSettingRepository settings;

	public NotificationMessages(UserSettingRepository settings) {
		this.settings = settings;
	}

	/** The body of a post changed. */
	public String bodyChanged(ChangeActor actor, Post post) {
		return who(actor) + postLink(post) + " 내용을 수정했습니다.";
	}

	/** A comment on a post. */
	public String commentAdded(ChangeActor actor, Post post) {
		return who(actor) + postLink(post) + "에 댓글을 달았습니다.";
	}

	/** A reply to a comment on a post. */
	public String replyAdded(ChangeActor actor, Post post) {
		return who(actor) + postLink(post) + "의 댓글에 답글을 달았습니다.";
	}

	/** A decision or an issue on a post, linked to its ADR screen; {@code action} is the rest of the sentence. */
	public String decisionChanged(ChangeActor actor, Post post, String action) {
		return who(actor) + architectureLink(post) + "에 " + action + ".";
	}

	/** An invitation to a circle; it names no token and no accept link, the invitation mail carries them. */
	public String circleInvited(ChangeActor actor, Circle circle) {
		return who(actor) + circleLink(circle) + "에 초대했습니다. 초대 메일을 확인해 주세요.";
	}

	/** A user added to a circle by a member, without an invitation. */
	public String circleAdded(ChangeActor actor, Circle circle) {
		return who(actor) + circleLink(circle) + "에 추가했습니다.";
	}

	/** A user joined a circle, told to the members of it. */
	public String memberJoined(long joinedUserId, Circle circle) {
		return nameOf(joinedUserId) + ": " + circleLink(circle) + "에 들어왔습니다.";
	}

	/** A post is listed in a circle, for its members. */
	public String circlePostAdded(ChangeActor actor, Circle circle, Post post) {
		return who(actor) + circleLink(circle) + "에 " + postLink(post) + " 글을 올렸습니다.";
	}

	/** "name: " before the sentence; an agent's change names the owner of its key. */
	private String who(ChangeActor actor) {
		String name = nameOf(actor.userId());
		return (actor.kind() == AuthorKind.AGENT ? name + "의 에이전트" : name) + ": ";
	}

	private String nameOf(long userId) {
		String nick = this.settings.findById(userId).map((setting) -> setting.nick()).orElse(null);
		return MarkdownText.escape(nick == null || nick.isBlank() ? UNKNOWN_NAME : nick);
	}

	private static String postLink(Post post) {
		return "[" + MarkdownText.escape(post.title()) + "](/post/" + post.slug() + ")";
	}

	private static String architectureLink(Post post) {
		return "[" + MarkdownText.escape(post.title()) + "](/post/" + post.slug() + "/architecture)";
	}

	private static String circleLink(Circle circle) {
		return "[" + MarkdownText.escape(circle.name()) + "](/circle/" + circle.slug() + ")";
	}

}
