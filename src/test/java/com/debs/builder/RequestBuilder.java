package com.debs.builder;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;

import io.restassured.RestAssured;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

/**
 * RequestBuilder — constructs and fires a RestAssured request
 * from a resolved JSON request node.
 *
 * Uses io.restassured.RestAssured.given() with spec(baseSpec) so that
 * RequestSpecification is always fully resolved and importable by callers.
 */
public class RequestBuilder {
 
    public static Response execute(RequestSpecification baseSpec, JsonNode resolvedRequest) {
 
        String method   = resolvedRequest.get("method").asText().toUpperCase();
        String endpoint = resolvedRequest.get("endpoint").asText();
 
        // Start fresh from given() merging the caller's base spec (auth, filters, base URI)
        RequestSpecification req = RestAssured.given().spec(baseSpec);
 
        // Headers from JSON (merged on top of base spec headers)
        JsonNode headersNode = resolvedRequest.get("headers");
        if (headersNode != null && !headersNode.isNull()) {
            req = req.headers(toMap(headersNode));
        }
 
        // Query params (only used for GET/search requests)
        JsonNode qpNode = resolvedRequest.get("queryParams");
        if (qpNode != null && !qpNode.isNull()) {
            req = req.queryParams(toMap(qpNode));
        }
 
        // Request body (skipped for GET / DELETE with no body)
        JsonNode bodyNode = resolvedRequest.get("body");
        if (bodyNode != null && !bodyNode.isNull()) {
            req = req.body(bodyNode.toString());
        }
 
        // Fire request by HTTP method
        return switch (method) {
            case "POST"   -> req.post(endpoint).then().extract().response();
            case "PATCH"  -> req.patch(endpoint).then().extract().response();
            case "PUT"    -> req.put(endpoint).then().extract().response();
            case "DELETE" -> req.delete(endpoint).then().extract().response();
            default       -> req.get(endpoint).then().extract().response();   // GET
        };
    }
 
    private static Map<String, String> toMap(JsonNode node) {
        Map<String, String> map = new HashMap<>();
//        node.fields().forEachRemaining(e -> map.put(e.getKey(), e.getValue().asText()));
        Iterator<Map.Entry<String, JsonNode>> fields = node.fields();

        while (fields.hasNext()) {
            Map.Entry<String, JsonNode> entry = fields.next();

            String key = entry.getKey();
            String value = entry.getValue().asText();

            map.put(key, value);
        }
        return map;
    }
}