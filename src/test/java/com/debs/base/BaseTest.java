package com.debs.base;

import static io.restassured.RestAssured.given;

import org.testng.annotations.AfterSuite;
import org.testng.annotations.BeforeSuite;

import com.debs.tests.LearnFrameworkTest;
import com.debs.utility.ConfigManager;
import com.debs.utility.FakerDataResolver;

import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.filter.log.RequestLoggingFilter;
import io.restassured.filter.log.ResponseLoggingFilter;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;

/**
 * BaseTest — configures RestAssured once per suite. All test classes extend
 * this.
 *
 * getSpec() returns io.restassured.specification.RequestSpecification — import
 * this type in any subclass that passes it to RequestBuilder.execute().
 */
public class BaseTest {

	protected static RequestSpecification BASE_SPEC;

	@BeforeSuite(alwaysRun = true)
	public void globalSetup() {
		String token = ConfigManager.getGithubToken();
		String baseUrl = ConfigManager.getBaseUrl();
		 String user    = ConfigManager.getGithubUsername();
		 
	        // Debug print — mask token middle so it's safe to log
	        String masked = (token == null || token.length() < 8)
	            ? "NOT SET"
	            : token.substring(0, 4) + "****" + token.substring(token.length() - 4);
	        System.out.println("=================================================");
	        System.out.println("BaseTest Setup");
	        System.out.println("  Base URL : " + baseUrl);
	        System.out.println("  Username : " + user);
	        System.out.println("  Token    : " + masked);
	        System.out.println("=================================================");

		if (token == null || token.isBlank() || token.startsWith("${")) {
			throw new IllegalStateException(
					"GITHUB_TOKEN is not set. " + "Pass via -DGITHUB_TOKEN=ghp_xxx or set env variable GITHUB_TOKEN.");
		}

		RestAssured.baseURI = baseUrl;
		RestAssured.useRelaxedHTTPSValidation();

		BASE_SPEC = new RequestSpecBuilder().setBaseUri(baseUrl).setContentType(ContentType.JSON)
				.addHeader("Authorization", "Bearer " + token).addHeader("Accept", "application/vnd.github+json")
				.build();

		FakerDataResolver.clearStored();

		System.out.println("BaseTest setup complete. BaseURI: " + baseUrl);
		System.out.println("GitHub user: " + ConfigManager.getGithubUsername());
	}

	/**
	 * Returns a per-test RequestSpecification with Allure Captures:
Request details
Response details
Attaches them to Allure report + request/response
	 * logging. Return type: io.restassured.specification.RequestSpecification
	 *
	 * Subclasses must import io.restassured.specification.RequestSpecification if
	 * they store this return value in a local variable or pass it to a method that
	 * declares RequestSpecification as a parameter type.
	 * Create a reusable API request builder with logging and reporting baked in.
	 * given()
    .spec(BASE_SPEC)
    .filter(new AllureRestAssured())
.when()
    .get("/users")
.then()
    .log().ifValidationFails();  logs only on failure
	 */
	protected RequestSpecification getSpec() {
		return given().spec(BASE_SPEC).filter(new AllureRestAssured());//.filter(new RequestLoggingFilter()).filter(new ResponseLoggingFilter());
	}

	
	@AfterSuite
	public void tearDown() {
		FakerDataResolver.clearStored();
		LearnFrameworkTest.clearStoredData();
	}
}
