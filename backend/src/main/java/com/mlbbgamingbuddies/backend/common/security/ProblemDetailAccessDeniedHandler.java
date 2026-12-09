package com.mlbbgamingbuddies.backend.common.security;

import java.io.IOException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.json.JsonMapper;

/** 403 (including CSRF failures) as RFC 7807 ProblemDetail. */
@Component
public class ProblemDetailAccessDeniedHandler implements AccessDeniedHandler {

	private final JsonMapper mapper;

	public ProblemDetailAccessDeniedHandler(JsonMapper mapper) {
		this.mapper = mapper;
	}

	@Override
	public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException ex)
			throws IOException {
		ProblemWriter.write(mapper, response, ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "Access denied"));
	}

}
