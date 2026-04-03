package com.debs.utility;

/**
 * ConfigManager — reads config from: 1. JVM system properties
 * (-Dgithub.token=...) 2. Environment variables (GITHUB_TOKEN=...) 3.
 * config.properties file (fallback)
 *
 * Priority: JVM prop > env var > properties file
 */
public class ConfigManager {

	private static final java.util.Properties props = new java.util.Properties();

	static {
		try (var is = ResourceLoader.loadFile("config/config.properties")) {
			if (is != null)
				props.load(is);
		} catch (Exception e) {
			System.err.println("[ConfigManager] Could not load config.properties: " + e.getMessage());
		}
	}

	public static String get(String key) {
		// 1. JVM system property
		String val = System.getProperty(key);
		if (val != null && !val.isBlank())
			return val;

		// 2. Environment variable (convert dots to underscores, uppercase)
		String envKey = key.replace(".", "_").toUpperCase();
		val = System.getenv(envKey);
		if (val != null && !val.isBlank())
			return val;

		// 3. Properties file
		//Key does NOT exist
		//Returns "" (empty string) instead of null
		return props.getProperty(key, "");
	}

	public static String getBaseUrl() {
		String env = System.getProperty("test.environment") != null ? System.getProperty("test.environment"): "qa";
		return get(env+".base.url");
	}

	public static String getGithubToken() {
		return get("github.token");
	}

	public static String getGithubUsername() {
		return get("github.username");
	}

	public static int getThreadCount() {
		return Integer.parseInt(get("thread.count").isBlank() ? "3" : get("thread.count"));
	}

	//Connect timeout = “How long will I wait for someone to pick up the phone?”
	public static int getConnectTimeout() {
		return Integer.parseInt(get("connect.timeout").isBlank() ? "10000" : get("connect.timeout"));
	}

	//Read timeout = “Once they pick up, how long will I wait for them to speak?”
	public static int getReadTimeout() {
		return Integer.parseInt(get("read.timeout").isBlank() ? "15000" : get("read.timeout"));
	}
}
