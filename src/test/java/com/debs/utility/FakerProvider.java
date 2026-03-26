package com.debs.utility;

import com.github.javafaker.Faker;

/**
 * FakerProvider — one Faker instance per thread.
 * Safe for parallel test execution.
 */
public class FakerProvider {

    private static final ThreadLocal<Faker> FAKER =
            ThreadLocal.withInitial(Faker::new);

    public static Faker get() {
        return FAKER.get();
    }
}