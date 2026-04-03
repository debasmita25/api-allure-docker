package com.debs.tests;

import java.util.List;
import java.util.Map;

import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import com.debc.assertions.AssertionEngine;
import com.debs.base.BaseTest;
import com.debs.builder.RequestBuilder;
import com.debs.utility.FakerDataResolver;
import com.debs.utility.TestDataLoader;
import com.fasterxml.jackson.databind.JsonNode;

import io.qameta.allure.Allure;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import io.restassured.response.Response;

/**
 * GitHubRepoTest — Data-driven parallel test class for GitHub Repository API.
 *
 * Covers:
 *   TC_GH_001  POST   /user/repos              → Create repository
 *   TC_GH_002  GET    /repos/{owner}/{repo}     → Get repository
 *   TC_GH_003  PATCH  /repos/{owner}/{repo}     → Update repository
 *   TC_GH_004  PUT    /repos/{owner}/{repo}/topics → Add topics
 *   TC_GH_005  GET    /search/repositories      → Search repositories
 *   TC_GH_006  DELETE /repos/{owner}/{repo}     → Delete repository
 *
 * Execution order is enforced via @Test(priority=...) so that
 * Create → Get → Update → Topics → Search → Delete flows correctly.
 * The DataProvider feeds additional payload variations per operation.
 */
@Epic("GitHub REST API")
@Feature("Repository Management")
public class GitHubRepoTest extends BaseTest {
 
    private static final String TEST_DATA_FILE = "github_repo_tests.json";
 
    // ═════════════════════════════════════════════════════════════════════════
    //  DATA PROVIDERS
    // ═════════════════════════════════════════════════════════════════════════
 
    /**
     * Provides TC_GH_001 — Create repo.
     * parallel=true means each row fires in its own thread.
     */
    @DataProvider(name = "createRepoData", parallel = true)
    public Object[][] createRepoData() {
        return buildProvider("TC_GH_001");
    }
 
    @DataProvider(name = "getRepoData", parallel = true)
    public Object[][] getRepoData() {
        return buildProvider("TC_GH_002");
    }
 
    @DataProvider(name = "updateRepoData", parallel = true)
    public Object[][] updateRepoData() {
        return buildProvider("TC_GH_003");
    }
 
    @DataProvider(name = "addTopicsData", parallel = true)
    public Object[][] addTopicsData() {
        return buildProvider("TC_GH_004");
    }
 
    @DataProvider(name = "searchRepoData", parallel = true)
    public Object[][] searchRepoData() {
        return buildProvider("TC_GH_005");
    }
 
    @DataProvider(name = "deleteRepoData", parallel = true)
    public Object[][] deleteRepoData() {
        return buildProvider("TC_GH_006");
    }
 
    // ═════════════════════════════════════════════════════════════════════════
    //  TEST METHODS
    // ═════════════════════════════════════════════════════════════════════════
 
    /**
     * TC_GH_001 — Create Repository
     * After creation, stores repoName and repoOwner for downstream tests.
     */
    @Test(
        dataProvider  = "createRepoData",
        priority      = 1,
        groups        = {"smoke", "crud"},
        description   = "Create a new GitHub repository"
    )
    @Story("Create Repository")
    @Severity(SeverityLevel.BLOCKER)
    public void testCreateRepository(JsonNode testCase) {
        String testCaseId = testCase.get("testCaseId").asText();
        Allure.label("testCaseId", testCaseId);
        Allure.description(testCase.get("description").asText());
 
        // Resolve faker + env placeholders in the full test case
        FakerDataResolver.ResolvedData resolved =
            FakerDataResolver.resolve(testCase.get("request"));
 
        attachGeneratedData(testCaseId, resolved.values);
 
        Response response = RequestBuilder.execute(getSpec(), resolved.node);
 
        attachResponse(testCaseId, response);
 
        // ── Store repoName from response for subsequent tests ──────────────
        JsonNode storeFields = testCase.get("assertions").get("storeResponseFields");
        if (storeFields != null) {
            storeFields.fields().forEachRemaining(entry -> {
                String jsonPath = entry.getValue().asText();
                String value    = response.jsonPath().getString(jsonPath);
                FakerDataResolver.store(entry.getKey(), value);
                Allure.step("📦 Stored " + entry.getKey() + " = " + value);
                
            });
        }
 
        AssertionEngine.run(testCase.get("assertions"), response, testCaseId);
    }
 
    /**
     * TC_GH_002 — Get Repository
     * Uses {{stored.repoName}} resolved from Create response.
     */
    @Test(
        dataProvider  = "getRepoData",
        priority      = 2,
        groups        = {"smoke", "crud"},
        description   = "Get a GitHub repository by owner and repo name",
        dependsOnMethods = "testCreateRepository",enabled =true
    )
    @Story("Get Repository")
    @Severity(SeverityLevel.CRITICAL)
    public void testGetRepository(JsonNode testCase) {
        executeGenericTest(testCase);
    }
 
    /**
     * TC_GH_003 — Update Repository
     * PATCHes description, homepage, wiki flag.
     */
    @Test(
        dataProvider  = "updateRepoData",
        priority      = 3,
        groups        = {"crud"},
        description   = "Update repository metadata",
        dependsOnMethods = "testGetRepository",enabled =true
    )
    @Story("Update Repository")
    @Severity(SeverityLevel.NORMAL)
    public void testUpdateRepository(JsonNode testCase) {
        executeGenericTest(testCase);
    }
 
    /**
     * TC_GH_004 — Add Repository Topics
     * Replaces all topics via PUT.
     */
    @Test(
        dataProvider  = "addTopicsData",
        priority      = 4,
        groups        = {"topics"},
        description   = "Add topics to a GitHub repository",
        dependsOnMethods = "testUpdateRepository",enabled =true
    )
    @Story("Repository Topics")
    @Severity(SeverityLevel.NORMAL)
    public void testAddRepositoryTopics(JsonNode testCase) {
        executeGenericTest(testCase);
    }
 
    /**
     * TC_GH_005 — Search Repositories
     * Runs independently — no dependency on created repo.
     */
    @Test(
        dataProvider  = "searchRepoData",
        priority      = 5,
        groups        = {"smoke", "search"},
        description   = "Search GitHub repositories",enabled =true
    )
    @Story("Search Repositories")
    @Severity(SeverityLevel.NORMAL)
    public void testSearchRepositories(JsonNode testCase) {
        executeGenericTest(testCase);
    }
 
    /**
     * TC_GH_006 — Delete Repository
     * Must run last; depends on Create succeeding.
     */
    @Test(
        dataProvider  = "deleteRepoData",
        priority      = 6,
        groups        = {"crud", "cleanup"},
        description   = "Delete a GitHub repository",
        alwaysRun     = true,
        dependsOnMethods = {"testUpdateRepository","testAddRepositoryTopics","testCreateRepository"},enabled =true
    )
    @Story("Delete Repository")
    @Severity(SeverityLevel.CRITICAL)
    public void testDeleteRepository(JsonNode testCase) {
        executeGenericTest(testCase);
    }
 
    // ═════════════════════════════════════════════════════════════════════════
    //  SHARED EXECUTION ENGINE
    // ═════════════════════════════════════════════════════════════════════════
 
    private void executeGenericTest(JsonNode testCase) {
        String testCaseId = testCase.get("testCaseId").asText();
        Allure.label("testCaseId", testCaseId);
        Allure.description(testCase.get("description").asText());
 
        // Resolve faker + env + stored placeholders
        FakerDataResolver.ResolvedData resolved =
            FakerDataResolver.resolve(testCase.get("request"));
 
        attachGeneratedData(testCaseId, resolved.values);
 
        Response response = RequestBuilder.execute(getSpec(), resolved.node);
 
        attachResponse(testCaseId, response);
 
        AssertionEngine.run(testCase.get("assertions"), response, testCaseId);
    }
 
    // ═════════════════════════════════════════════════════════════════════════
    //  HELPERS
    // ═════════════════════════════════════════════════════════════════════════
 
    /** Builds a TestNG DataProvider Object[][] from testCaseId */
    private Object[][] buildProvider(String testCaseId) {
        List<JsonNode> all = TestDataLoader.loadEnabledTestCases(TEST_DATA_FILE);
        return all.stream()
            .filter(tc -> tc.get("testCaseId").asText().equals(testCaseId))
            .map(tc -> new Object[]{tc})
            .toArray(Object[][]::new);
    }
 
    private void attachGeneratedData(String testCaseId, Map<String, String> values) {
        if (values.isEmpty()) return;
        StringBuilder sb = new StringBuilder();
        values.forEach((k, v) -> sb.append(k).append(": ").append(v).append("\n"));
        Allure.addAttachment("🎲 Faker Data — " + testCaseId, sb.toString());
    }
 
    private void attachResponse(String testCaseId, Response response) {
        String body = response.getBody().asString();
        if (body != null && !body.isBlank()) {
            Allure.addAttachment(
                "📨 Response — " + testCaseId + " [" + response.getStatusCode() + "]",
                "application/json",
                body,
                ".json"
            );
        }
    }
}