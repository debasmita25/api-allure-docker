package com.debc.assertions;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.testng.Assert;

import com.debs.utility.ConfigManager;
import com.debs.utility.FakerDataResolver;
import com.fasterxml.jackson.databind.JsonNode;

import io.qameta.allure.Allure;
import io.restassured.response.Response;

/**
 * AssertionEngine — executes all assertions defined in the JSON test case.
 *
 * Supported conditions:
 *   notNull       — field exists and is not null
 *   equals        — field value equals expected string
 *   contains      — field value contains expected substring
 *   notEquals     — field value does not equal expected string
 *   greaterThan   — field numeric value > expected
 *   lessThan      — field numeric value < expected
 *   sizeAtLeast   — array size >= expected
 *   isEmpty       — field is empty string or null
 *   startsWith    — field starts with expected string
 *
 * FIX: assertion "value" fields now resolve {{env.*}} and {{stored.*}}
 * placeholders before comparison, so values like "{{env.GITHUB_USERNAME}}"
 * are compared as "testemail120325-hub" rather than the raw placeholder string.
 */
public class AssertionEngine {
 
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{(\\w+)\\.(\\S+?)}}");
 
    public static void run(JsonNode assertions, Response response, String testCaseId) {
 
        // 1. Status code
        int expectedStatus = assertions.get("expectedStatusCode").asInt();
        Assert.assertEquals(
            response.getStatusCode(), expectedStatus,
            "[" + testCaseId + "] Expected status " + expectedStatus
                + " but got " + response.getStatusCode()
        );
        Allure.step("✅ Status code: " + response.getStatusCode());
 
        // 2. Response time
        long maxMs = assertions.get("responseTimeMs").asLong();
        Assert.assertTrue(
            response.getTime() < maxMs,
            "[" + testCaseId + "] Response time " + response.getTime()
                + "ms exceeded " + maxMs + "ms"
        );
        Allure.step("✅ Response time: " + response.getTime() + "ms (max: " + maxMs + "ms)");
 
        // 3. JSONPath assertions (skip for 204 No Content)
        JsonNode jsonPathAssertions = assertions.get("jsonPathAssertions");
        if (jsonPathAssertions == null || response.getStatusCode() == 204) return;
 
        for (JsonNode assertion : jsonPathAssertions) {
            String path      = assertion.get("path").asText();
            String condition = assertion.get("condition").asText();
 
            // Resolve {{env.*}} and {{stored.*}} in the expected value before asserting
            String expected  = assertion.has("value")
                ? resolveAssertionValue(assertion.get("value").asText())
                : null;
 
            runSingleAssertion(response, testCaseId, path, condition, expected);
        }
    }
 
    /**
     * Resolves {{env.*}} and {{stored.*}} placeholders in assertion value fields.
     *
     * {{faker.*}} is intentionally excluded — faker generates a new random value
     * on every call so it would never match what was sent in the request body.
     */
    private static String resolveAssertionValue(String value) {
        if (value == null) return null;
 
        Matcher m = PLACEHOLDER.matcher(value);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            String namespace = m.group(1);
            String key       = m.group(2);
            String resolved  = switch (namespace) {
                case "env"    -> ConfigManager.get(key.toLowerCase().replace("_", "."));
                case "stored" -> FakerDataResolver.getStored(key);
                default       -> m.group(0); // leave unknown placeholders unchanged
            };
            m.appendReplacement(sb, Matcher.quoteReplacement(resolved));
        }
        m.appendTail(sb);
        return sb.toString();
    }
 
    private static void runSingleAssertion(Response response, String testCaseId,
                                            String path, String condition, String expected) {
        String label = "[" + testCaseId + "] " + path;
 
        switch (condition) {
 
            case "notNull" -> {
                Object val = response.jsonPath().get(path);
                Assert.assertNotNull(val, label + " expected notNull but was null");
                Allure.step("✅ notNull: " + path + " = " + val);
            }
 
            case "isEmpty" -> {
                Object val = response.jsonPath().get(path);
                Assert.assertTrue(val == null || val.toString().isEmpty(),
                    label + " expected empty but was: " + val);
                Allure.step("✅ isEmpty: " + path);
            }
 
            case "equals" -> {
                // expected is already resolved — e.g. "testemail120325-hub" not "{{env.GITHUB_USERNAME}}"
                String actual = response.jsonPath().getString(path);
                Assert.assertEquals(actual, expected,
                    label + " expected '" + expected + "' but got '" + actual + "'");
                Allure.step("✅ equals: " + path + " = " + actual);
            }
 
            case "notEquals" -> {
                String actual = response.jsonPath().getString(path);
                Assert.assertNotEquals(actual, expected,
                    label + " expected NOT '" + expected + "' but got same value");
                Allure.step("✅ notEquals: " + path);
            }
 
            case "contains" -> {
                String actual = response.jsonPath().getString(path);
                Assert.assertNotNull(actual, label + " is null, cannot check contains");
                Assert.assertTrue(actual.contains(expected),
                    label + " expected to contain '" + expected + "' but got '" + actual + "'");
                Allure.step("✅ contains: " + path + " contains '" + expected + "'");
            }
 
            case "startsWith" -> {
                String actual = response.jsonPath().getString(path);
                Assert.assertNotNull(actual, label + " is null");
                Assert.assertTrue(actual.startsWith(expected),
                    label + " expected to start with '" + expected + "' but got '" + actual + "'");
                Allure.step("✅ startsWith: " + path);
            }
 
            case "greaterThan" -> {
                int actual    = response.jsonPath().getInt(path);
                int threshold = Integer.parseInt(expected);
                Assert.assertTrue(actual > threshold,
                    label + " expected > " + threshold + " but got " + actual);
                Allure.step("✅ greaterThan: " + path + " = " + actual + " > " + threshold);
            }
 
            case "lessThan" -> {
                int actual    = response.jsonPath().getInt(path);
                int threshold = Integer.parseInt(expected);
                Assert.assertTrue(actual < threshold,
                    label + " expected < " + threshold + " but got " + actual);
                Allure.step("✅ lessThan: " + path + " = " + actual + " < " + threshold);
            }
 
            case "sizeAtLeast" -> {
                java.util.List<?> list = response.jsonPath().getList(path);
                Assert.assertNotNull(list, label + " array is null");
                int minSize = Integer.parseInt(expected);
                Assert.assertTrue(list.size() >= minSize,
                    label + " expected size >= " + minSize + " but got " + list.size());
                Allure.step("✅ sizeAtLeast: " + path + " has " + list.size() + " items");
            }
 
            default -> throw new IllegalArgumentException(
                "Unknown assertion condition: '" + condition + "' in " + testCaseId);
        }
    }
}

