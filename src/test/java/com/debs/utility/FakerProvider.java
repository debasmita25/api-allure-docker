package com.debs.utility;

import com.github.javafaker.Faker;

/**
 * FakerProvider — one Faker instance per thread.
 * Safe for parallel test execution.
 */
public class FakerProvider {

	private static final ThreadLocal<Faker> FAKER = new ThreadLocal<Faker>() ;
	
	public static Faker get() {
	    Faker faker = FAKER.get();
	    if (faker == null) {
	        faker = new Faker();
	        FAKER.set(faker);
	    }
	    return faker;
	}
}