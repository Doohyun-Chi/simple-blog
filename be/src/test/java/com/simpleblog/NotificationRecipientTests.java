package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;

import com.simpleblog.dto.ChangeActor;
import com.simpleblog.dto.ChangeEvent.CircleInvited;
import com.simpleblog.dto.ChangeEvent.CircleMemberJoined;
import com.simpleblog.dto.ChangeEvent.CommentPosted;
import com.simpleblog.dto.ChangeEvent.CirclePostShared;
import com.simpleblog.dto.ChangeEvent.DecisionChange;
import com.simpleblog.dto.ChangeEvent.DecisionChanged;
import com.simpleblog.dto.ChangeEvent.PostBodyChanged;
import com.simpleblog.entity.AuthorKind;
import com.simpleblog.service.CircleInvitedProcessor;
import com.simpleblog.service.CircleMemberJoinedProcessor;
import com.simpleblog.service.CirclePostSharedProcessor;
import com.simpleblog.service.CommentPostedProcessor;
import com.simpleblog.service.DecisionChangedProcessor;
import com.simpleblog.service.PostBodyChangedProcessor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

/**
 * Who is told of each change (architecture-for-notification, Event Generation), one test for each row of the table and the rules
 * under it. The processors run on the fixtures of the circle tests, in a transaction that is rolled back. Fixture users: 101 the
 * Captain of team-alpha and team-beta, 102 the EDITOR and author of the posts 10 and 11, 103 a READER of team-alpha, 105 a newbie.
 */
@SpringBootTest
@Transactional
@Sql(statements = { CircleFixtures.SQL, CirclePostFixtures.SQL })
class NotificationRecipientTests {

	private static final ChangeActor CAPTAIN = new ChangeActor(101, AuthorKind.USER);

	private static final ChangeActor EDITOR = new ChangeActor(102, AuthorKind.USER);

	private static final ChangeActor READER = new ChangeActor(103, AuthorKind.USER);

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private PostBodyChangedProcessor posts;

	@Autowired
	private CommentPostedProcessor comments;

	@Autowired
	private DecisionChangedProcessor decisions;

	@Autowired
	private CircleInvitedProcessor circleInvited;

	@Autowired
	private CircleMemberJoinedProcessor circleMemberJoined;

	@Autowired
	private CirclePostSharedProcessor circlePostShared;

	@BeforeEach
	void publishedPostOfTheEditorIsListedInTeamAlpha() {
		this.jdbcTemplate.update("insert into tb_circle_post (POST_ID, CIRCLE_ID, LISTED_DATETIME, ALLOW_COEDIT) values (11, 1,"
				+ " '2026-12-03 00:00:00', false)");
	}

	@Test
	void aRootCommentIsToldToThePostAuthorOnly() {
		long root = comment(11, 103, null);
		this.comments.process(new CommentPosted(11, root, READER));
		assertThat(titlesOf(102)).containsExactly("새 댓글이 달렸습니다");
		assertThat(countOf(101)).isZero();
		assertThat(countOf(103)).isZero();
	}

	@Test
	void aCommentOnYourOwnPostTellsNobody() {
		long root = comment(11, 102, null);
		this.comments.process(new CommentPosted(11, root, EDITOR));
		assertThat(countOf(102)).isZero();
	}

	@Test
	void aReplyIsToldToTheAuthorOfTheCommentAndToThePostAuthor() {
		long root = comment(11, 103, null);
		long reply = comment(11, 101, root);
		this.comments.process(new CommentPosted(11, reply, CAPTAIN));
		assertThat(titlesOf(103)).containsExactly("새 답글이 달렸습니다");
		assertThat(titlesOf(102)).containsExactly("새 답글이 달렸습니다");
	}

	@Test
	void aUserWhoIsBothTheReplyTargetAndThePostAuthorIsToldOnce() {
		long root = comment(11, 102, null);
		long reply = comment(11, 103, root);
		this.comments.process(new CommentPosted(11, reply, READER));
		assertThat(countOf(102)).isEqualTo(1);
	}

	@Test
	void aReplyAuthorWhoCanNoLongerReadThePostIsToldNothing() {
		// Post 10 is a private post of team-beta: 103 is not in that circle, so 103 cannot read it now.
		this.jdbcTemplate.update("update tb_post set status = 'private' where id = 10");
		this.jdbcTemplate.update("insert into tb_circle_post (POST_ID, CIRCLE_ID, LISTED_DATETIME, ALLOW_COEDIT) values (10, 2,"
				+ " '2026-12-02 00:00:00', false)");
		long root = comment(10, 103, null);
		long reply = comment(10, 101, root);
		this.comments.process(new CommentPosted(10, reply, CAPTAIN));
		assertThat(countOf(103)).isZero();
		assertThat(titlesOf(102)).containsExactly("새 답글이 달렸습니다");
	}

	@Test
	void aBodyChangeWaitsForThePostAuthor() {
		this.posts.process(new PostBodyChanged(11, CAPTAIN));
		assertThat(this.jdbcTemplate.queryForObject("select count(*) from tb_user_inbox where user_id = 102 and published_datetime is"
				+ " null", Long.class)).isEqualTo(1);
	}

	@Test
	void aBodyChangeByThePostAuthorTellsNobody() {
		this.posts.process(new PostBodyChanged(11, EDITOR));
		assertThat(countOf(102)).isZero();
	}

	@Test
	void aBodyChangeByAnAgentIsToldToTheOwnerOfItsKey() {
		this.posts.process(new PostBodyChanged(11, new ChangeActor(102, AuthorKind.AGENT)));
		assertThat(countOf(102)).isEqualTo(1);
	}

	@Test
	void aBodyChangeOfAPostDeletedMeanwhileIsSkipped() {
		this.posts.process(new PostBodyChanged(9999, CAPTAIN));
		assertThat(countOf(102)).isZero();
	}

	@Test
	void aPendingDecisionIsToldToThePostAuthor() {
		this.decisions.process(new DecisionChanged(11, 1, 1L, DecisionChange.PENDING_ADDED, CAPTAIN));
		assertThat(titlesOf(102)).containsExactly("승인이 필요한 결정이 올라왔습니다");
	}

	@Test
	void anOpinionAndAnIssueAreToldToThePostAuthor() {
		this.decisions.process(new DecisionChanged(11, 1, null, DecisionChange.OPINION_ADDED, READER));
		this.decisions.process(new DecisionChanged(11, 2, null, DecisionChange.ISSUE_RAISED, READER));
		assertThat(titlesOf(102)).containsExactlyInAnyOrder("새 의견이 올라왔습니다", "새 이슈가 올라왔습니다");
	}

	@Test
	void anApprovalIsToldToTheAuthorOfTheDecision() {
		decisionRow(7001, 102, "USER");
		this.decisions.process(new DecisionChanged(11, 1, 7001L, DecisionChange.APPROVED, CAPTAIN));
		assertThat(titlesOf(102)).containsExactly("결정이 승인되었습니다");
	}

	@Test
	void aRevocationByTheAuthorOfTheDecisionTellsNobody() {
		decisionRow(7002, 102, "USER");
		this.decisions.process(new DecisionChanged(11, 1, 7002L, DecisionChange.REVOKED, EDITOR));
		assertThat(countOf(102)).isZero();
	}

	@Test
	void aRevocationOfAnAgentDecisionIsToldToTheOwnerOfItsKey() {
		decisionRow(7003, 102, "AGENT");
		this.decisions.process(new DecisionChanged(11, 1, 7003L, DecisionChange.REVOKED, CAPTAIN));
		assertThat(titlesOf(102)).containsExactly("결정이 철회되었습니다");
	}

	@Test
	void anInvitationReachesTheUserWithTheAddressWhateverTheCase() {
		this.circleInvited.process(new CircleInvited(1, "  NewBie@Example.COM ", CAPTAIN));
		assertThat(titlesOf(105)).containsExactly("써클에 초대되었습니다");
	}

	@Test
	void anInvitationToAnAddressWithoutAUserIsNotAlerted() {
		this.circleInvited.process(new CircleInvited(1, "nobody@example.com", CAPTAIN));
		assertThat(this.jdbcTemplate.queryForObject("select count(*) from tb_user_inbox", Long.class)).isZero();
	}

	@Test
	void aMemberWhoJoinedByInvitationIsToldToTheOtherMembersOnly() {
		this.circleMemberJoined.process(new CircleMemberJoined(1, 105, false, new ChangeActor(105, AuthorKind.USER)));
		assertThat(titlesOf(101)).containsExactly("써클에 새 멤버가 들어왔습니다");
		assertThat(titlesOf(102)).containsExactly("써클에 새 멤버가 들어왔습니다");
		assertThat(titlesOf(103)).containsExactly("써클에 새 멤버가 들어왔습니다");
		assertThat(countOf(105)).isZero();
	}

	@Test
	void aUserAddedDirectlyIsToldAndTheMembersAreToldExceptTheAdder() {
		this.circleMemberJoined.process(new CircleMemberJoined(1, 105, true, CAPTAIN));
		assertThat(titlesOf(105)).containsExactly("써클에 추가되었습니다");
		assertThat(countOf(101)).isZero();
		assertThat(titlesOf(102)).containsExactly("써클에 새 멤버가 들어왔습니다");
		assertThat(titlesOf(103)).containsExactly("써클에 새 멤버가 들어왔습니다");
	}

	@Test
	void aPostListedInACircleIsToldToItsMembersExceptTheActor() {
		this.circlePostShared.process(new CirclePostShared(1, 11, EDITOR));
		assertThat(countOf(102)).isZero();
		assertThat(titlesOf(101)).containsExactly("써클에 새 글이 올라왔습니다");
		assertThat(titlesOf(103)).containsExactly("써클에 새 글이 올라왔습니다");
	}

	@Test
	void aPostListedAgainAfterItWasUnlinkedIsNotToldAgain() {
		this.jdbcTemplate.update("insert into tb_circle_audit_log (CIRCLE_ID, POST_ID, ACTOR_ID, ACTOR_KIND, CHANNEL, ACTION,"
				+ " CREATED_DATETIME) values (1, 11, 102, 'USER', 'WEB', 'POST_UNLINK', '2026-12-04 00:00:00')");
		this.circlePostShared.process(new CirclePostShared(1, 11, EDITOR));
		assertThat(countOf(101)).isZero();
		assertThat(countOf(103)).isZero();
	}

	@Test
	void aPostUnpublishedBeforeTheShareIsNotToldAgain() {
		this.jdbcTemplate.update("insert into tb_circle_audit_log (CIRCLE_ID, POST_ID, ACTOR_ID, ACTOR_KIND, CHANNEL, ACTION,"
				+ " CREATED_DATETIME) values (1, 11, 102, 'USER', 'WEB', 'POST_UNPUBLISH', '2026-12-04 00:00:00')");
		this.circlePostShared.process(new CirclePostShared(1, 11, EDITOR));
		assertThat(countOf(101)).isZero();
		assertThat(countOf(103)).isZero();
	}

	@Test
	void aPostSharedForTheFirstTimeIsToldOnceToEachMemberWhoCanRead() {
		this.circlePostShared.process(new CirclePostShared(1, 11, EDITOR));
		assertThat(countOf(101)).isEqualTo(1);
		assertThat(countOf(103)).isEqualTo(1);
		assertThat(countOf(102)).isZero();
	}

	private long comment(long postId, long authorId, Long parentId) {
		long id = this.jdbcTemplate.queryForObject("select coalesce(max(id), 0) + 1 from tb_post_inline_comment", Long.class);
		this.jdbcTemplate.update("insert into tb_post_inline_comment (ID, POST_ID, PARENT_ID, ANCHOR_KEY, ANCHOR_TEXT, AUTHOR_KIND,"
				+ " AUTHOR_ID, COMMENT, RESOLVED, CREATED_DATETIME) values (?, ?, ?, ?, ?, 'USER', ?, 'c', 0, '2026-12-04 00:00:00')",
				id, postId, parentId, parentId == null ? "key-" + id : null, parentId == null ? "text" : null, authorId);
		return id;
	}

	private void decisionRow(long id, long authorId, String kind) {
		this.jdbcTemplate.update("insert into tb_decision (ID, ISSUE_ID, CONTENT, STATUS, AUTHOR_KIND, AUTHOR_ID, CREATED_DATETIME)"
				+ " values (?, 1, 'd', 'DECIDED', ?, ?, '2026-12-04 00:00:00')", id, kind, authorId);
	}

	private long countOf(long userId) {
		return this.jdbcTemplate.queryForObject("select count(*) from tb_user_inbox where user_id = ?", Long.class, userId);
	}

	private java.util.List<String> titlesOf(long userId) {
		return this.jdbcTemplate.queryForList("select title from tb_user_inbox where user_id = ?", String.class, userId);
	}

}
