package com.debs.utility;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public class TestDataLoader {
	private static final ObjectMapper MAPPER = new ObjectMapper();

	/** Load all test cases from a JSON array file under /testdata/ */
	public static List<JsonNode> loadTestCases(String fileName) {
		JsonNode array = loadJson("/testdata/" + fileName);
		List<JsonNode> list = new ArrayList<>();
		array.forEach(list::add);
		return list;
	}

	/** Load only enabled test cases */
	public static List<JsonNode> loadEnabledTestCases(String fileName) {
		List<JsonNode> all = loadTestCases(fileName);
		List<JsonNode> enabled = new ArrayList<>();
		for (JsonNode tc : all) {
			JsonNode enabledNode = tc.get("enabled");
			if (enabledNode == null || enabledNode.asBoolean(true)) {
				enabled.add(tc);
			}
		}
		return enabled;
	}

	/** Load test cases filtered by group name */
	public static List<JsonNode> loadTestCasesByGroup(String fileName, String group) {
		List<JsonNode> all = loadEnabledTestCases(fileName);
		List<JsonNode> filtered = new ArrayList<>();
		for (JsonNode tc : all) {
			JsonNode grpNode = tc.get("group");
			if (grpNode != null && grpNode.asText().equals(group)) {
				filtered.add(tc);
			}
		}
		return filtered;
	}

	public static String toJsonString(JsonNode node) {
		return node.toString();
	}

	private static JsonNode loadJson(String path) {
		try (InputStream is = TestDataLoader.class.getResourceAsStream(path)) {
			if (is == null)
				throw new RuntimeException("Test data file not found on classpath: " + path);
			return MAPPER.readTree(is);
		} catch (Exception e) {
			throw new RuntimeException("Failed to parse JSON from: " + path, e);
		}
	}
}
