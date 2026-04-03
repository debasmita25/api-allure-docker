package com.debs.tests;

import static io.restassured.RestAssured.given;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchema;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.testng.annotations.Test;

import com.debs.utility.ResourceLoader;

public class RoughTests {

	@Test
	public void validateRepoSchema() {

		InputStream is=null;
		try {
			is = ResourceLoader.loadFile("schemafiles/getrepo-schema.json");
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}

//		// Convert safely
//		String schema=null;
//		try {
//			schema = new String(is.readAllBytes(), StandardCharsets.UTF_8);
//		} catch (IOException e) {
//			// TODO Auto-generated catch block
//			e.printStackTrace();
//		}
//
//		// Debug (VERY IMPORTANT)
//		System.out.println(schema);

		given()
		.when()
		    .get("https://api.github.com/repos/{owner}/{repo}",
		         "testemail120325-hub",
		         "repo_1774941087547")
		.then()
		    .log().ifValidationFails()
		    .statusCode(200)
		    .body(matchesJsonSchema(is));
		
	}

}
