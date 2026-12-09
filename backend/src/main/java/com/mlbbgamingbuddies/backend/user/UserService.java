package com.mlbbgamingbuddies.backend.user;

import java.time.Clock;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.mlbbgamingbuddies.backend.auth.AuthProperties;
import com.mlbbgamingbuddies.backend.user.domain.Role;
import com.mlbbgamingbuddies.backend.user.domain.User;

@Service
public class UserService {

	private static final int MAX_PAGE_SIZE = 100;

	private final UserRepository users;
	private final AuthProperties props;
	private final Clock clock;

	public UserService(UserRepository users, AuthProperties props, Clock clock) {
		this.users = users;
		this.props = props;
		this.clock = clock;
	}

	/** Finds the user by Google subject or creates a PLAYER; seeds ADMIN from ADMIN_EMAILS. */
	@Transactional
	public User upsertFromGoogle(String googleSub, String email, String name, String avatarUrl) {
		String normalizedEmail = email.trim().toLowerCase();
		var now = clock.instant();
		String displayName = (name == null || name.isBlank()) ? normalizedEmail : name;
		User user = users.findByGoogleSub(googleSub).orElse(null);
		if (user == null) {
			if (users.findByEmail(normalizedEmail).isPresent()) {
				throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already belongs to another account");
			}
			user = new User(googleSub, normalizedEmail, displayName, avatarUrl, now);
		}
		user.recordLogin(normalizedEmail, displayName, avatarUrl, now);
		if (props.adminEmails().contains(normalizedEmail)) {
			user.addRole(Role.ADMIN, now);
		}
		return users.save(user);
	}

	@Transactional(readOnly = true)
	public Page<User> search(String q, int page, int size) {
		int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
		return users.search(q == null ? "" : q.trim(), PageRequest.of(Math.max(page, 0), safeSize, Sort.by("id")));
	}

	@Transactional
	public User ban(long actorId, long targetId, String reason) {
		if (actorId == targetId) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "You cannot ban yourself");
		}
		User user = get(targetId);
		user.ban(reason, clock.instant());
		return user;
	}

	@Transactional
	public User unban(long targetId) {
		User user = get(targetId);
		user.unban(clock.instant());
		return user;
	}

	@Transactional
	public User setRoles(long actorId, long targetId, Set<Role> roles) {
		if (actorId == targetId && !roles.contains(Role.ADMIN)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "You cannot remove your own ADMIN role");
		}
		User user = get(targetId);
		user.setRoles(roles, clock.instant());
		return user;
	}

	private User get(long id) {
		return users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
	}

}
