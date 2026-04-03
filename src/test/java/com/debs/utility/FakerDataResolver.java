package com.debs.utility;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.github.javafaker.Faker;


/**
 * FakerDataResolver — resolves three types of placeholders in JSON:
 *
 * {{faker.repoName}} → dynamically generated value
 * {{env.GITHUB_USERNAME}} → environment/config value
 * {{stored.repoName}} → value stored from a previous response
 *
 * FIX: Replaced ThreadLocal<Map> with ConcurrentHashMap so that values
 * stored by one test thread (e.g. TC_GH_001) are visible to all subsequent
 * tests regardless of which thread they run on.
 *
 * clearStored() should be called once in @AfterSuite (in BaseTest),
 * NOT in @AfterMethod — doing so would wipe shared values between
 * dependent tests.
 */
public class FakerDataResolver {
 
    private static final ObjectMapper MAPPER = new ObjectMapper();
    //basic \\{\\{\\w+\\.\\w+}}  w supports[0-9A-Za-z] and _ S supports everything except whitespace
    //❌ No extraction ,Avoids greedy bugs without ? matcher will consume }} also with ? matcher stops before }}
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{(\\w+)\\.(\\S+?)}}");
 
    /**
     * Shared, thread-safe store for values captured from API responses.
     *
     * Previously ThreadLocal<Map<String, String>> — that gave each thread
     * its own isolated map, so TC_GH_006 could never see what TC_GH_001 stored.
     */
    //This statement defines a thread-safe, class-level key-value store using ConcurrentHashMap, where the reference is 
    //immutable (final) but the contents are mutable, enabling safe shared state management in concurrent environments.
    private static final Map<String, String> STORED = new ConcurrentHashMap<>();
 
    // ── Public API ────────────────────────────────────────────────────────────
 
    public static ResolvedData resolve(JsonNode node) {
        Map<String, String> generated = new HashMap<>();
        JsonNode resolved = resolveNode(node, generated);
        return new ResolvedData(resolved, generated);
    }
 
    /**
     * Store a value extracted from an API response for use in subsequent requests.
     * e.g. store("repoName", "test-repo-abcd-123")
     */
    public static void store(String key, String value) {
        STORED.put(key, value);
    }
 
    /**
     * Retrieve a previously stored value.
     * Throws IllegalStateException if the key is missing — gives a clear
     * failure message instead of silently building a broken URL like
     * /repos/owner/UNRESOLVED_repoName.
     */
    public static String getStored(String key) {
        String val = STORED.get(key);
        if (val == null) {
            throw new IllegalStateException(
                "[FakerDataResolver] '{{stored." + key + "}}' is not set. " +
                "Did the test that stores this value run first and pass? " +
                "(Check storeResponseFields in the producer test case.)"
            );
        }
        return val;
    }
 
    /**
     * Clear all stored values. Call this in @AfterSuite only — NOT @AfterMethod,
     * as that would erase values that dependent tests still need.
     */
    public static void clearStored() {
        STORED.clear();
    }
    
  
 
    // ── Resolution Logic ──────────────────────────────────────────────────────
 
    private static JsonNode resolveNode(JsonNode node, Map<String, String> generated) {
        if (node == null || node.isNull())
            return node;
 
        if (node.isObject()) {
            ObjectNode result = MAPPER.createObjectNode();
            Iterator<Map.Entry<String, JsonNode>> fields = node.fields();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> e = fields.next();
                result.set(e.getKey(), resolveNode(e.getValue(), generated));
            }
            return result;
        }
 
        if (node.isArray()) {
            ArrayNode result = MAPPER.createArrayNode();
            node.forEach(child -> result.add(resolveNode(child, generated)));
            return result;
        }
 
        if (node.isTextual()) {
            String resolved = resolvePlaceholders(node.asText(), generated);
            return MAPPER.getNodeFactory().textNode(resolved);
        }
 
        return node;
    }
 
    private static String resolvePlaceholders(String text, Map<String, String> generated) {
        Matcher m = PLACEHOLDER.matcher(text);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            String namespace = m.group(1); // faker | env | stored
            String key       = m.group(2);
            String value = switch (namespace) {
                case "faker"  -> generateFakerValue(key, generated);
                case "env"    -> ConfigManager.get(key.toLowerCase().replace("_", "."));
                case "stored" -> getStored(key); // throws clearly if missing
                default       -> m.group(0);     // return placeholder unchanged
            };
            m.appendReplacement(sb, Matcher.quoteReplacement(value));
        }
        m.appendTail(sb);
        return sb.toString();
    }
 
    private static String generateFakerValue(String key, Map<String, String> generated) {
        // Reuse within the same test for consistency
        if (generated.containsKey(key))
            return generated.get(key);
 
        Faker f = FakerProvider.get();
        String value = switch (key) {
            // ── GitHub-specific ──────────────────────────────
            case "repoName" -> "test-repo-" + f.letterify("????").toLowerCase() + "-" + f.number().numberBetween(100, 999);
            case "topic"    -> f.hacker().adjective().toLowerCase().replaceAll("[^a-z0-9-]", "-");
            case "topic2"   -> f.hacker().noun().toLowerCase().replaceAll("[^a-z0-9-]", "-");
            case "slug"     -> f.internet().slug();
 
            // ── Generic ──────────────────────────────────────
            case "name"      -> f.name().fullName();
            case "firstName" -> f.name().firstName();
            case "lastName"  -> f.name().lastName();
            case "email"     -> f.internet().emailAddress();
            case "username"  -> f.name().username();
            case "sentence"  -> f.lorem().sentence(6);
            case "word"      -> f.lorem().word();
            case "url"       -> "https://" + f.internet().domainName();
            case "uuid"      -> f.internet().uuid();
            case "number"    -> String.valueOf(f.number().numberBetween(1, 9999));
            case "phone"     -> f.phoneNumber().phoneNumber();
            case "company"   -> f.company().name();
            default          -> f.lorem().word();
        };
 
        generated.put(key, value);
        return value;
    }
 
    // ── Result Holder ─────────────────────────────────────────────────────────
 
    public static class ResolvedData {
        public final JsonNode node;
        public final Map<String, String> values;
 
        public ResolvedData(JsonNode node, Map<String, String> values) {
            this.node   = node;
            this.values = values;
        }
    }
}