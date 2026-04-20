package com.connectorjournal.connector.client;

public record HttpResponse<T>(int statusCode, T body, String retryAfter) {
}