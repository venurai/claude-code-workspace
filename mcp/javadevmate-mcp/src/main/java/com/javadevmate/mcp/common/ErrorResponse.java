package com.javadevmate.mcp.common;

/** Error body returned for every 4xx response: { "message": string }. */
public record ErrorResponse(String message) {
}
