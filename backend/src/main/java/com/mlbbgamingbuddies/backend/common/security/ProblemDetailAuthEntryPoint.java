package com.mlbbgamingbuddies.backend.common.security;

import java.io.IOException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.json.JsonMapper;

/** 401 as RFC 7807 ProblemDetail. */
@Component
public class ProblemDetailAuthEntryPoint implements AuthenticationEntryPoint {

	private final JsonMapper mapper;

	public ProblemDetailAuthEntryPoint(JsonMapper mapper) {
		this.mapper = mapper;
	}

	@Override
	public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException ex)
			throws IOException {
		ProblemWriter.write(mapper, response, ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED,
				"Authentication required"));
	}

}
