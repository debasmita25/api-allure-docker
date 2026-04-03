package com.debs.tests;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import com.debs.base.BaseTest;
import com.debs.utility.ConfigManager;
import com.debs.utility.ResourceLoader;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.github.javafaker.Faker;

import io.qameta.allure.Allure;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.http.Headers;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

public class LearnFrameworkTest extends BaseTest {

	// MAPPER OBJECT FOR accessing JsonNode
	private static final ObjectMapper MAPPER = new ObjectMapper();
	private static String TEST_DATA_FILE = null;
	private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{(\\w+)\\.(\\S+?)}}");

//	  public static void main(String[] args)
//	    {
//	    	LearnFrameworkTest lft=new LearnFrameworkTest();
//	    
//	    	lft.execute();
//	    }

	public static JsonNode testDataReader(String path) {
		try {
			InputStream in = ResourceLoader.loadFile(path);
			if (in == null)
				throw new IllegalStateException("Data file not loaded");
			return MAPPER.readTree(in);
		} catch (IOException e) {
			// TODO Auto-generated catch block
			System.out.println(e.getMessage());
		}
		return null;

	}

	public static List<JsonNode> getEnabledList(String path) {
		JsonNode array = testDataReader(path);
		List<JsonNode> enabled = new ArrayList<>();
		for (JsonNode tc : array) {
			JsonNode enabledNode = tc.get("enabled");
			if (enabledNode == null || enabledNode.asBoolean(true)) {
				enabled.add(tc);
			}
		}

		return enabled;
	}

	@DataProvider(parallel = true)
	public Object[][] gettestSearchData(Method m) {
		String methodName = m.getName();
		String className = m.getDeclaringClass().getSimpleName();
//		  String class
		TEST_DATA_FILE = "testdata/" + className + ".json";
		return buildProvider("REPO_SEARCH");

	}

	@DataProvider(parallel = true)
	public Object[][] gettestMultipartData(Method m) {
		String methodName = m.getName();
		String className = m.getDeclaringClass().getSimpleName();
//		  String class
		TEST_DATA_FILE = "testdata/" + className + ".json";
		return buildProvider("MULTIPART");

	}
	
	public Object[][] buildProvider(String group) {
		List<JsonNode> all = getEnabledList(TEST_DATA_FILE);
		// result list is created to add only "SEARCH_REPO" group
		// Wrap it in Object[] (required by TestNG)
		List<Object[]> result = new ArrayList<>();
		for (JsonNode tc : all) {
			if (tc.get("group").asText().equals(group))
				result.add(new Object[] { tc });
		}
		// Convert list → Object[][]
		return result.toArray(new Object[0][]);
	}

	private static class MyResolvedClass {
		public final JsonNode resolvedNode;
		public final Map<String, String> values;

		public MyResolvedClass(JsonNode resolvedNode, Map<String, String> generated) {
			this.resolvedNode = resolvedNode;
			this.values = generated;
		}
	}

	private static MyResolvedClass resolve(JsonNode node) {
		Map<String, String> generated = new HashMap<>();
		JsonNode resolved = resolvedData(node, generated);
		return new MyResolvedClass(resolved, generated);
	}

	private static JsonNode resolvedData(JsonNode node, Map<String, String> generated) {
		// check if node is empty or null then return node
		if (node == null || node.isNull())
			return node;

		// check if the node is Object
		if (node.isObject()) {
			ObjectNode result = MAPPER.createObjectNode();
			Iterator<Map.Entry<String, JsonNode>> entries = node.fields();
			while (entries.hasNext()) {
				Map.Entry<String, JsonNode> entry = entries.next();
				String key = entry.getKey();
				JsonNode valueJsonNode = entry.getValue();
				System.out.println(key + "----------" + valueJsonNode);
				result.set(key, resolvedData(valueJsonNode, generated));

			}

			return result;
		}

		if (node.isArray()) {
			ArrayNode result = MAPPER.createArrayNode();
			node.forEach(child -> result.add(resolvedData(child, generated)));
			return result;
		}

		if (node.isTextual()) {
			// check if its Text then send for placeholder resolution
			String resolvedText = placeHolderResolution(node.asText(), generated);
			System.out.println(resolvedText);
			return MAPPER.getNodeFactory().textNode(resolvedText);
		}

		return node;
	}

	private static final Map<String, String> STORED = new ConcurrentHashMap<>();

	public void storeData(String key, String value) {
		STORED.put(key, value);
	}

	public static void clearStoredData() {
		STORED.clear();
	}

	public static String getStoredData(String key) {
		String value = STORED.get(key);
		if (value == null) {
			throw new IllegalStateException(key + " NOT SET");
		}

		return value;
	}

	private static final ThreadLocal<Faker> FAKER = new ThreadLocal<Faker>();

	public static Faker getFaker() {
		Faker faker = FAKER.get();
		if (faker == null)

		{
			faker = new Faker();
			FAKER.set(faker);
		}
		return faker;
	}

	private static String generateFakerValue(String key, Map<String, String> generated) {
		// check if key exists in generated then return the same value
		if (generated.containsKey(key))
			return generated.get(key);
		Faker f = getFaker();
		String value = switch (key) {
		case "name" -> f.name().firstName();
		case "repoName" -> "repoName_" + f.letterify("????").toLowerCase() + "-" + f.number().numberBetween(100, 999);
		case "sentence" -> f.book().title();
		case "slug" -> f.internet().slug();
		case "topic" -> f.hacker().adjective().toLowerCase().replaceAll("[^a-z0-9-]", "-");
		case "topic2" -> f.hacker().noun().toLowerCase().replaceAll("[^a-z0-9-]", "-");
		default -> f.number().digits(4);
		};

		generated.put(key, value);
		return value;
	}

	private static String placeHolderResolution(String text, Map<String, String> generated) {
		Matcher m = PLACEHOLDER.matcher(text);
		StringBuffer sb = new StringBuffer();
		while (m.find()) {
			String namespace = m.group(1);
			String key = m.group(2);
			String value = switch (namespace) {
			case "faker" -> generateFakerValue(key, generated);
			case "env" -> ConfigManager.get(key.toLowerCase().replace("_", "."));
			case "stored" -> getStoredData(key);
			default -> m.group(0); // return placeholder as it is
			};

			// append substring before match and matched value to sb
			m.appendReplacement(sb, Matcher.quoteReplacement(value));
		}
		m.appendTail(sb);
		return sb.toString();
	}

	@Story("Search Repositories")
	@Severity(SeverityLevel.CRITICAL)
	@Test(dataProvider = "gettestSearchData")
	public void testSearch(JsonNode tc) {

		// List<JsonNode> enabledList = getEnabledList(TEST_DATA_FILE);
		Allure.label("testCaseId", tc.get("testCaseId").asText());
		Allure.description(tc.get("description").asText());
		// FakerDataResolver.ResolvedData resolved =
		// FakerDataResolver.resolve(tc.get("request"));

		LearnFrameworkTest.MyResolvedClass resolved = resolve(tc.get("request"));

		System.out.println(resolved.resolvedNode);
		System.out.println(resolved.values);

		JsonNode resolvedRequest = resolved.resolvedNode;
		Map<String, String> resolvedValues = resolved.values;

		Response res = requestBuilder(getSpec(), resolvedRequest);
//	    	attachResponse(res, tc.get("testCaseId").asText());
		run(res, tc.get("assertions"), tc.get("testCaseId").asText());
		System.out.println(res.statusCode());
		Assert.assertEquals(res.statusCode(), 200);
	}

	public void run(Response resp, JsonNode assertion, String testCaseId) {
		Assert.assertEquals(resp.getStatusCode(), assertion.get("expectedStatusCode").asInt());
		Allure.step("Responsecode :" + resp.getStatusCode());

		Assert.assertTrue(resp.getTime() < assertion.get("responseTimeMs").asLong());
		Allure.step("Response Time" + resp.getTime());

		JsonNode isHeaders = assertion.get("headers");
		if (isHeaders != null) {
			Headers actualHeaders = resp.getHeaders();
			for (JsonNode header : isHeaders) {

				Iterator<String> expectedHeaderNames = header.fieldNames();
				while (expectedHeaderNames.hasNext()) {
					String hName = expectedHeaderNames.next();
					// System.out.println(hName+" "+actualHeaders.getValue(hName));
					Assert.assertEquals(actualHeaders.getValue(hName), header.get(hName).asText());
					Allure.step("header :" + hName + " : " + actualHeaders.getValue(hName));

				}

			}

		}
		JsonNode jsonPathAssertions = assertion.get("jsonPathAssertions");
		if (jsonPathAssertions == null || (resp.getStatusCode()) == 204) // No Content
		{
			return;
		}
		for (JsonNode assertn : jsonPathAssertions) {
			String path = assertn.get("path").asText();
			String condition = assertn.get("condition").asText();
			String expected = assertn.has("value") ? assertResolution(assertn.get("value").asText()) : null;

			runSingleAssertion(resp, testCaseId, path, condition, expected);

		}
	}

	private static void runSingleAssertion(Response resp, String testCaseId, String path, String condition,
			String expected) {
		String label = " [" + testCaseId + "] " + path;

		switch (condition) {
		case "notNull" -> {
			Object actualValue = resp.jsonPath().get(path);
			Assert.assertNotNull(actualValue, "should be NotNull but Null");
//			  Allure.step("notNull" + path + "="+actualValue);
			Allure.step("✅ notNull: " + path + " = " + actualValue);
		}
		case "equals" -> {
			String actualValue = resp.jsonPath().getString(path);
			Assert.assertEquals(actualValue, expected, actualValue + "is not equal to " + expected);
			Allure.step("equals " + path + " equals " + actualValue);

		}
		/*
		 * | JSON Type | Java Type (`JsonPath.get()`) | | ----------- |
		 * ---------------------------- | public static String getType(Object value) {
		 * if (value instanceof Map) return "OBJECT"; if (value instanceof List) return
		 * "ARRAY"; if (value instanceof Number) return "NUMBER"; if (value instanceof
		 * String) return "STRING"; if (value instanceof Boolean) return "BOOLEAN";
		 * return "UNKNOWN"; } | Object `{}` | `Map<String, Object>` | | Array `[]` |
		 * `List<Object>` | | Number | `Number` | | String | `String` | | Boolean |
		 * `Boolean` |
		 * 
		 */

		case "contains" -> {
			String actualValue = resp.jsonPath().getString(path);
			Assert.assertTrue(actualValue.contains(expected), "actualValue does not contain " + expected);
			Allure.step("contains " + path + "contains " + expected);
		}

		/*
		 * field exists public static boolean hasKey(Response response, String path,
		 * String key) { Map<String, Object> map = response.jsonPath().getMap(path);
		 * return map != null && map.containsKey(key); }
		 */

		case "sizeAtLeast" -> {
			List list = resp.jsonPath().getList(path);
			int actualListSize = list.size();
			int minSize = Integer.parseInt(expected);
			Assert.assertTrue(actualListSize >= minSize, label + "atleast " + minSize + "but got " + actualListSize);
			Allure.step("sizeAtLeast" + path + "has" + actualListSize + " items");
		}

		case "greaterThan" -> {
			int actualValue = resp.jsonPath().getInt(path);
			int expectedValue = Integer.parseInt(expected);
			Assert.assertTrue(actualValue > expectedValue,
					label + actualValue + " should be greater than " + expectedValue + "but got lesser");
			Allure.step("greaterThan" + path + actualValue + ">" + expectedValue);

		}

		case "lessThan" -> {
			int actualValue = resp.jsonPath().getInt(path);
			int expectedValue = Integer.parseInt(expected);
			Assert.assertTrue(actualValue < expectedValue,
					label + actualValue + " should be less than " + expectedValue + "but got greater");
			Allure.step("lessThan" + path + actualValue + "<" + expectedValue);

		}

		case "isEmpty " -> {
			Object actualValue = resp.jsonPath().get(path);
			Assert.assertTrue(actualValue == null || actualValue.toString().isEmpty(),
					label + "should be empty but not Empty");
			Allure.step("isEmpty : " + path);
		}

		case "startWith" -> {
			String actualValue = resp.jsonPath().getString(path);
			Assert.assertNotNull(actualValue != null);
			Assert.assertTrue(actualValue.startsWith(expected), actualValue + " does not start with " + expected);
			Allure.step("startWith" + path + " starts with " + expected);
		}

		case "notEquals" -> {
			String actualValue = resp.jsonPath().getString(path);
			Assert.assertNotEquals(actualValue, expected, actualValue + " is equals to " + expected);
			Allure.step("notEquals" + path + " not equals to " + expected);
		}

		}
		;

	}

	public static String assertResolution(String text) {
		Matcher m = PLACEHOLDER.matcher(text);
		StringBuffer sb = new StringBuffer();
		while (m.find()) {
			String namespace = m.group(1);
			String key = m.group(2);
			String value = switch (namespace) {
			case "env" -> ConfigManager.get(key.toLowerCase().replace("_", "."));
			case "stored" -> getStoredData(key);
			default -> m.group(0);
			};

			m.appendReplacement(sb, Matcher.quoteReplacement(value));
		}

		m.appendTail(sb);
		return sb.toString();
	}

	public void attachResponse(Response res, String testCaseId) {
		String body = res.getBody().asString();
		Allure.addAttachment(testCaseId, body);
	}

	public Response requestBuilder(RequestSpecification spec, JsonNode resolvedRequest) {
		// INITIAL SPECIFICATION
		RequestSpecification req = RestAssured.given().spec(spec);
		System.out.println(req);

		// ENDPOINT
		String endpoint = resolvedRequest.get("endpoint").asText();
		String method = resolvedRequest.get("method").asText().toUpperCase();

		// Header
		System.out.println("===========HEADER RETRIVED=================");
		JsonNode headerNode = resolvedRequest.get("headers");
		if (headerNode != null && !headerNode.isEmpty()) {
			System.out.println(toMap(headerNode));

			req = req.headers(toMap(headerNode));
		}

		// QUERY PARAMETER
		System.out.println("===========QUERY RETRIVED=================");
		JsonNode queryNode = resolvedRequest.get("queryParams");
		if (queryNode != null && !queryNode.isEmpty()) {
			System.out.println(toMap(queryNode));

			req = req.queryParams(toMap(queryNode));
		}

		// FORM PARAMETER
		JsonNode formNode = resolvedRequest.get("formParams");

		if (formNode != null && !formNode.isEmpty()) {
			req = req.formParams(toMap(formNode));
		}

		// AUTH

		/*
		 * { "auth": { "type": "bearer", "token": "abc123" } }
		 */
		JsonNode authNode = resolvedRequest.get("auth");

		if (authNode != null && !authNode.isEmpty()) {

			String type = authNode.get("type").asText();

			switch (type.toLowerCase()) {

			case "bearer":
				String token = authNode.get("token").asText();
				req = req.header("Authorization", "Bearer " + token);
				break;

			case "basic":
				String username = authNode.get("username").asText();
				String password = authNode.get("password").asText();
				req = req.auth().basic(username, password);
				break;
			}
		}

		// MULTIPART
		/*
		 * { "multipart": { "file": "src/test/resources/test.pdf", "description":
		 * "test file" } }
		 */
		JsonNode multipartNode = resolvedRequest.get("multipart");
		if (multipartNode != null && !multipartNode.isEmpty()) {
			Map<String, String> map = toMap(multipartNode); // UTILITY METHOD
			for (Map.Entry<String, String> entry : map.entrySet()) {
				String key = entry.getKey();
				String value = entry.getValue();
				System.out.println(key + " multipart " + value);
				if (key.toLowerCase().contains("file")) {
					File file = ResourceLoader.resolveFile(value);
					if (file != null) {
						System.out.println("I am FOUND");
						req = req.multiPart(key, file);
					}
					else
						throw new RuntimeException("File not found: " + value);
				} else {
					req = req.multiPart(key, value);
				}
			}
		}

		System.out.println("===========BODY RETRIVED=================");

		System.out.println(resolvedRequest.get("body").toString());

		String apiBody = resolvedRequest.get("body").toString();
		if (apiBody != null && !apiBody.isBlank() && !apiBody.isEmpty())
			req = req.body(apiBody);

		// Response res=null;

		return switch (method) {
		case "POST" -> req.post(endpoint).then().extract().response();
		case "PUT" -> req.put(endpoint).then().extract().response();
		case "PATCH" -> req.patch(endpoint).then().extract().response();
		case "DELETE" -> req.delete(endpoint).then().extract().response();
		default -> req.get(endpoint).then().extract().response();
		};
	}

	private static Map<String, String> toMap(JsonNode parameters) {
		Map<String, String> map = new HashMap<>();
		Iterator<Map.Entry<String, JsonNode>> fields = parameters.fields();
		while (fields.hasNext()) {
			Map.Entry<String, JsonNode> entry = fields.next();
			System.out.println(entry.getKey() + "======" + entry.getValue());
			map.put(entry.getKey(), entry.getValue().asText());
		}

		return map;
	}

	@Test(dataProvider="gettestMultipartData")
	public void testMultipart(JsonNode tc) {
		RequestSpecification req= RestAssured.given().baseUri("https://example.com").contentType(ContentType.MULTIPART).filter(new AllureRestAssured());
		System.out.println(tc.isEmpty() +" ? ");
		JsonNode resolvedRequest=tc.get("request");
		JsonNode multipartNode = resolvedRequest.get("multipart");
		if (multipartNode != null && !multipartNode.isEmpty()) {
			Map<String, String> map = toMap(multipartNode); // UTILITY METHOD
			System.out.println(map.size());
			for (Map.Entry<String, String> entry : map.entrySet()) {
				String key = entry.getKey();
				String value = entry.getValue();
				System.out.println(key + " multipart " + value);
				if (key.toLowerCase().equals("file")) {
					File file = ResourceLoader.resolveFile(value);
					if (file != null) {
						System.out.println("I am FOUND");
						req = req.multiPart(key, file);
					}
				} else {
					req = req.multiPart(key, value);
				}
			}
		}
		
		System.out.println(req);
	}
}
