package com.connectorjournal.connector;

import java.util.Map;

public record Document(String id, String type, Map<String, Object> fields) {
}