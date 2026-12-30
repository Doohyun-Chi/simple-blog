package com.simpleblog.entity;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * The {@code TB_CIRCLE_MEMBER} table: a user's membership of a circle, with the role, the permission group and the extra
 * permissions. {@code circleId} and {@code userId} are logical references. {@code joinedDate} is KST.
 */
@Entity
@Table(name = "TB_CIRCLE_MEMBER")
public class CircleMember {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "ID")
	private Long id;

	@Column(name = "CIRCLE_ID")
	private Long circleId;

	@Column(name = "USER_ID")
	private Long userId;

	@Column(name = "ROLE")
	private CircleRole role;

	@Column(name = "PERMISSION_GROUP")
	private CirclePermissionGroup permissionGroup;

	@Convert(converter = CirclePermissionSetConverter.class)
	@Column(name = "PERMISSIONS")
	private Set<CirclePermission> permissions;

	@Column(name = "JOINED_DATE")
	private LocalDateTime joinedDate;

	protected CircleMember() {
	}

	/** A membership of the user in the circle, joined at {@code now}, with the given role, group and extra permissions. */
	public static CircleMember of(long circleId, long userId, CircleRole role, CirclePermissionGroup group,
			Set<CirclePermission> extra, LocalDateTime now) {
		CircleMember member = new CircleMember();
		member.circleId = circleId;
		member.userId = userId;
		member.role = role;
		member.permissionGroup = group;
		member.permissions = CirclePermission.enumSetOf(extra);
		member.joinedDate = now;
		return member;
	}

	public boolean isCaptain() {
		return this.role == CircleRole.CAPTAIN;
	}

	/** The permissions the member has: those of its group plus its extra ones. */
	public Set<CirclePermission> effectivePermissions() {
		EnumSet<CirclePermission> all = EnumSet.copyOf(CirclePermission.enumSetOf(this.permissionGroup.permissions()));
		all.addAll(this.permissions);
		return all;
	}

	public boolean can(CirclePermission permission) {
		return effectivePermissions().contains(permission);
	}

	/**
	 * Changes the role, the group and the extra permissions. A Captain who becomes Crew is stored as EDITOR with no extra
	 * permissions, whatever is asked, so the Captain's powers do not remain.
	 */
	public void change(CircleRole newRole, CirclePermissionGroup group, Set<CirclePermission> extra) {
		boolean demoted = isCaptain() && newRole == CircleRole.CREW;
		this.role = newRole;
		this.permissionGroup = demoted ? CirclePermissionGroup.EDITOR : group;
		this.permissions = demoted ? CirclePermission.enumSetOf(List.of()) : CirclePermission.enumSetOf(extra);
	}

	public Long id() {
		return this.id;
	}

	public Long circleId() {
		return this.circleId;
	}

	public Long userId() {
		return this.userId;
	}

	public CircleRole role() {
		return this.role;
	}

	public CirclePermissionGroup permissionGroup() {
		return this.permissionGroup;
	}

	/** The extra permissions beyond the group, as stored. */
	public Set<CirclePermission> permissions() {
		return this.permissions;
	}

	public LocalDateTime joinedDate() {
		return this.joinedDate;
	}

}
