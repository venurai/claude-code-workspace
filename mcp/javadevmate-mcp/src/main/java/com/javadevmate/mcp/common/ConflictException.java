package com.javadevmate.mcp.common;

/** Thrown when an operation conflicts with existing data (duplicate key, foreign key block). Mapped to HTTP 409. */
public class ConflictException extends RuntimeException {

	public ConflictException(String message) {
		super(message);
	}
}
