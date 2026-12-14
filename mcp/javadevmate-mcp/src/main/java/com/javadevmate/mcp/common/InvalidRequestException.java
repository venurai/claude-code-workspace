package com.javadevmate.mcp.common;

/** Thrown when input is invalid. Mapped to HTTP 400. */
public class InvalidRequestException extends RuntimeException {

	public InvalidRequestException(String message) {
		super(message);
	}
}
