package com.simpleblog;

import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.OidcLoginRequestPostProcessor;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** The members of a circle, the candidates and the changes of membership against H2, with {@link CircleFixtures}. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = CircleFixtures.SQL)
class CircleMemberControllerTests {

	private static final String MEMBERS = "/public/api/v1/circles/team-alpha/members";

	private static final String CANDIDATES = "/public/api/v1/circles/team-alpha/member-candidates";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private static OidcLoginRequestPostProcessor captain() {
		return TestUsers.signedInWithId("captain@example.com", 101);
	}

	private static OidcLoginRequestPostProcessor editor() {
		return TestUsers.signedInWithId("editor@example.com", 102);
	}

	private static OidcLoginRequestPostProcessor reader() {
		return TestUsers.signedInWithId("reader@example.com", 103);
	}

	@Test
	void showsTheEmailOnlyToACaptain() throws Exception {
		this.mockMvc.perform(get(MEMBERS).with(captain()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.members[0].userId").value(101))
			.andExpect(jsonPath("$.members[0].email").value("captain@example.com"));
		this.mockMvc.perform(get(MEMBERS).with(reader()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.members[0].email").doesNotExist());
	}

	@Test
	void addsAnExistingUserAsCrewOnlyWithTheAddPermission() throws Exception {
		this.mockMvc.perform(post(MEMBERS).with(reader()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"userId\": 105}"))
			.andExpect(status().isForbidden());
		this.mockMvc.perform(post(MEMBERS).with(editor()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"userId\": 105}"))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.role").value("CREW"))
			.andExpect(jsonPath("$.permissionGroup").value("EDITOR"))
			.andExpect(jsonPath("$.permissions").isEmpty())
			.andExpect(jsonPath("$.email").doesNotExist());
	}

	@Test
	void answersAnAlreadyMemberConflictAndAnUnknownUserNotFound() throws Exception {
		this.mockMvc.perform(post(MEMBERS).with(editor()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"userId\": 103}"))
			.andExpect(status().isConflict());
		this.mockMvc.perform(post(MEMBERS).with(editor()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"userId\": 999}"))
			.andExpect(status().isNotFound());
	}

	@Test
	void searchesCandidatesForAnAddHolderLeavingOutMembersAndUsersWithoutANick() throws Exception {
		this.mockMvc.perform(get(CANDIDATES).param("q", "c").with(editor())).andExpect(status().isBadRequest());
		this.mockMvc.perform(get(CANDIDATES).param("q", "CHI").with(editor()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.candidates[*].userId", hasItem(105)))
			.andExpect(jsonPath("$.candidates[*].userId", not(hasItem(101))))
			.andExpect(jsonPath("$.candidates[0].email").doesNotExist());
		this.mockMvc.perform(get(CANDIDATES).param("q", "%%").with(editor()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.candidates").isEmpty());
		this.mockMvc.perform(get(CANDIDATES).param("q", "chi").with(reader())).andExpect(status().isForbidden());
	}

	@Test
	void answersTheLastCaptainDemotionWithConflict() throws Exception {
		this.mockMvc.perform(put(MEMBERS + "/101").with(captain()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"role\": \"CREW\", \"permissionGroup\": \"ALL\", \"permissions\": []}"))
			.andExpect(status().isConflict());
	}

	@Test
	void rejectsAPromotionToCaptainWithAGroupOtherThanAll() throws Exception {
		this.mockMvc.perform(put(MEMBERS + "/102").with(captain()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"role\": \"CAPTAIN\", \"permissionGroup\": \"EDITOR\", \"permissions\": []}"))
			.andExpect(status().isBadRequest());
	}

	@Test
	void storesADemotedCaptainAsEditorWithoutExtraPermissions() throws Exception {
		this.mockMvc.perform(put(MEMBERS + "/102").with(captain()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"role\": \"CAPTAIN\", \"permissionGroup\": \"ALL\", \"permissions\": []}"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.role").value("CAPTAIN"));
		this.mockMvc.perform(put(MEMBERS + "/101").with(captain()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"role\": \"CREW\", \"permissionGroup\": \"ALL\", \"permissions\": [\"ADD\", \"REMOVE\"]}"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.role").value("CREW"))
			.andExpect(jsonPath("$.permissionGroup").value("EDITOR"))
			.andExpect(jsonPath("$.permissions").value(empty()));
	}

	@Test
	void letsOnlyACaptainChangeAMember() throws Exception {
		this.mockMvc.perform(put(MEMBERS + "/103").with(editor()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"role\": \"CREW\", \"permissionGroup\": \"EDITOR\", \"permissions\": []}"))
			.andExpect(status().isForbidden());
	}

	@Test
	void forbidsACrewMemberWithoutRemoveFromRemovingAnother() throws Exception {
		this.mockMvc.perform(delete(MEMBERS + "/103").with(editor()).with(csrf())).andExpect(status().isForbidden());
	}

	@Test
	void aRemovedMemberLosesTheCircle() throws Exception {
		this.mockMvc.perform(delete(MEMBERS + "/102").with(editor()).with(csrf())).andExpect(status().isNoContent());
		this.mockMvc.perform(get("/public/api/v1/circles/team-alpha").with(editor())).andExpect(status().isNotFound());
	}

	@Test
	void answersTheLastCaptainLeavingWithConflict() throws Exception {
		this.mockMvc.perform(delete(MEMBERS + "/101").with(captain()).with(csrf())).andExpect(status().isConflict());
	}

	@Test
	void leavesTheCircleThroughTheMeEndpointAndLosesTheAccess() throws Exception {
		this.mockMvc.perform(delete(MEMBERS + "/me").with(editor()).with(csrf())).andExpect(status().isNoContent());
		this.mockMvc.perform(get("/public/api/v1/circles/team-alpha").with(editor())).andExpect(status().isNotFound());
	}

	@Test
	void answersALeaveByANonMemberWithNotFound() throws Exception {
		this.mockMvc.perform(delete(MEMBERS + "/me").with(TestUsers.signedInWithId("outsider@example.com", 104)).with(csrf()))
			.andExpect(status().isNotFound());
	}

	@Test
	void answersTheLastCaptainLeavingThroughTheMeEndpointWithConflict() throws Exception {
		this.mockMvc.perform(delete(MEMBERS + "/me").with(captain()).with(csrf())).andExpect(status().isConflict());
	}

	@Test
	void refusesShareWhenAddingAMemberAndAddsNothing() throws Exception {
		this.mockMvc.perform(post(MEMBERS).with(editor()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"userId\": 105, \"permissions\": [\"SHARE\"]}"))
			.andExpect(status().isBadRequest());
		this.mockMvc.perform(post(MEMBERS).with(editor()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"userId\": 105}"))
			.andExpect(status().isCreated());
	}

	@Test
	void refusesShareWhenChangingAMemberAndKeepsTheStoredValues() throws Exception {
		this.mockMvc.perform(put(MEMBERS + "/102").with(captain()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"role\": \"CREW\", \"permissionGroup\": \"READER\", \"permissions\": [\"SHARE\"]}"))
			.andExpect(status().isBadRequest());
		this.mockMvc.perform(get(MEMBERS).with(captain()))
			.andExpect(jsonPath("$.members[?(@.userId == 102)].permissionGroup").value(hasItem("EDITOR")))
			.andExpect(jsonPath("$.members[?(@.userId == 102)].permissions").value(hasItem(hasItem("ADD"))));
	}

	@Test
	void answersAShareRequestFromAMemberWithoutAddOrANonMemberBeforeTheShareCheck() throws Exception {
		this.mockMvc.perform(post(MEMBERS).with(reader()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"userId\": 105, \"permissions\": [\"SHARE\"]}"))
			.andExpect(status().isForbidden());
		this.mockMvc.perform(post(MEMBERS).with(TestUsers.signedInWithId("outsider@example.com", 104)).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"userId\": 105, \"permissions\": [\"SHARE\"]}"))
			.andExpect(status().isNotFound());
		this.mockMvc.perform(put(MEMBERS + "/102").with(editor()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"role\": \"CREW\", \"permissionGroup\": \"READER\", \"permissions\": [\"SHARE\"]}"))
			.andExpect(status().isForbidden());
		this.mockMvc.perform(put(MEMBERS + "/102").with(TestUsers.signedInWithId("outsider@example.com", 104)).with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"role\": \"CREW\", \"permissionGroup\": \"READER\", \"permissions\": [\"SHARE\"]}"))
			.andExpect(status().isNotFound());
	}

	@Test
	void keepsTheStoredGroupAndPermissionsWhenAShareChangeIsRefused() throws Exception {
		List<Map<String, Object>> before = storedMemberOf(102);
		this.mockMvc.perform(put(MEMBERS + "/102").with(captain()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"role\": \"CREW\", \"permissionGroup\": \"READER\", \"permissions\": [\"SHARE\"]}"))
			.andExpect(status().isBadRequest());
		org.assertj.core.api.Assertions.assertThat(storedMemberOf(102)).isEqualTo(before);
	}

	private List<Map<String, Object>> storedMemberOf(long userId) {
		return this.jdbcTemplate.queryForList(
				"select ROLE, PERMISSION_GROUP, PERMISSIONS from tb_circle_member where CIRCLE_ID = 1 and USER_ID = ?", userId);
	}

}
