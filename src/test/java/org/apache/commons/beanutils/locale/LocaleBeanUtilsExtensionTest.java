/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.apache.commons.beanutils.locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectMethod;

import java.util.Locale;

import org.apache.commons.beanutils.locale.converters.IntegerLocaleConverter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.testkit.engine.EngineExecutionResults;
import org.junit.platform.testkit.engine.EngineTestKit;
import org.junitpioneer.jupiter.DefaultLocale;

/**
 * Exercises isolation through Jupiter callbacks, including failing and aborted test executions.
 */
@DefaultLocale("en")
@ResourceLock("org.apache.commons.beanutils.locale.LocaleBeanUtilsBean")
class LocaleBeanUtilsExtensionTest {

    /**
     * Fixtures selected explicitly by the test kit, rather than discovered as nested tests.
     */
    @IsolatedLocaleBeanUtils("en-US")
    static class UsFixture {

        /**
         * Checks that isolation takes effect before user setup.
         */
        @BeforeEach
        void beforeEach() {
            assertFreshState(Locale.US);
        }

        /**
         * Aborts after the extension has installed fresh state.
         */
        @Test
        void aborts() {
            assumeTrue(false, "expected test abort");
        }

        /**
         * Fails after the extension has installed fresh state.
         */
        @Test
        void fails() {
            fail("expected test failure");
        }

        /**
         * Changes both resources to exercise restoration of the original objects.
         */
        @Test
        void succeeds() {
            Locale.setDefault(Locale.GERMANY);
            LocaleBeanUtilsBean.setInstance(new LocaleBeanUtilsBean());
        }
    }

    /**
     * Inherits both the configuration and the test lifecycle.
     */
    static class InheritedFixture extends UsFixture {
    }

    /**
     * Fails in user setup, before the test method runs.
     */
    @IsolatedLocaleBeanUtils("en-US")
    static class SetupFailureFixture {

        /**
         * Fails after verifying that the extension ran before setup.
         */
        @BeforeEach
        void beforeEach() {
            assertFreshState(Locale.US);
            throw new IllegalStateException("expected setup failure");
        }

        /**
         * Must not be reached when setup fails.
         */
        @Test
        void test() {
            fail("test body should not run");
        }
    }

    /**
     * Uses the ambient locale without applying an override.
     */
    @IsolatedLocaleBeanUtils
    static class AmbientFixture {

        /**
         * Checks the fresh singleton's locale against the unchanged JVM locale.
         */
        @Test
        void test() {
            assertFreshState(Locale.ENGLISH);
        }
    }

    /**
     * Overrides the inherited class configuration on a method.
     */
    @IsolatedLocaleBeanUtils("en-US")
    static class MethodOverrideFixture {

        /**
         * Uses the method's locale.
         */
        @Test
        @IsolatedLocaleBeanUtils("de-DE")
        void test() {
            assertFreshState(Locale.GERMANY);
        }
    }

    /**
     * Rejects a malformed language tag before changing any state.
     */
    @IsolatedLocaleBeanUtils("invalid_tag")
    static class InvalidConfigurationFixture {

        /**
         * Must not be reached when configuration is invalid.
         */
        @Test
        void test() {
            fail("test body should not run");
        }
    }

    /**
     * Checks that a fresh singleton uses the configured locale and default settings.
     *
     * @param expectedLocale The expected locale.
     */
    private static void assertFreshState(final Locale expectedLocale) {
        assertEquals(expectedLocale, Locale.getDefault());
        final LocaleBeanUtilsBean bean = LocaleBeanUtilsBean.getLocaleBeanUtilsInstance();
        assertEquals(expectedLocale, bean.getDefaultLocale());
        assertFalse(bean.getLocaleConvertUtils().getApplyLocalized());
    }

    /**
     * Runs a fixture with the actual Jupiter engine.
     *
     * @param fixture The fixture class.
     * @param method The method to execute.
     * @return The execution results.
     */
    private static EngineExecutionResults execute(final Class<?> fixture, final String method) {
        return EngineTestKit.engine("junit-jupiter")
                .selectors(selectMethod(fixture, method))
                .configurationParameter("junit.jupiter.execution.parallel.enabled", "false")
                .execute();
    }

    /**
     * Verifies that failure comes from the intended lifecycle stage.
     *
     * @param results The fixture execution results.
     * @param message The expected failure message.
     */
    private static void assertFailure(final EngineExecutionResults results, final String message) {
        results.testEvents().assertStatistics(statistics -> statistics.started(1).failed(1));
        final TestExecutionResult result = results.testEvents().failed().list().get(0).getRequiredPayload(TestExecutionResult.class);
        assertEquals(message, result.getThrowable().get().getMessage());
    }

    /**
     * Verifies exact restoration of the original singleton, custom converters, and all default locale categories.
     *
     * @param fixture The fixture class.
     * @param method The method to execute.
     * @return The execution results.
     */
    private static EngineExecutionResults verifyRestoration(final Class<?> fixture, final String method) {
        final Locale originalLocale = Locale.getDefault();
        final Locale originalDisplayLocale = Locale.getDefault(Locale.Category.DISPLAY);
        final Locale originalFormatLocale = Locale.getDefault(Locale.Category.FORMAT);
        final LocaleBeanUtilsBean originalBean = LocaleBeanUtilsBean.getLocaleBeanUtilsInstance();
        final LocaleBeanUtilsBean savedBean = new LocaleBeanUtilsBean();
        final LocaleConverter converter = new IntegerLocaleConverter(Locale.ITALY);
        savedBean.getLocaleConvertUtils().setDefaultLocale(Locale.ITALY);
        savedBean.getLocaleConvertUtils().setApplyLocalized(true);
        savedBean.getLocaleConvertUtils().register(converter, Integer.class, Locale.ITALY);
        try {
            LocaleBeanUtilsBean.setInstance(savedBean);
            Locale.setDefault(Locale.Category.DISPLAY, Locale.JAPAN);
            Locale.setDefault(Locale.Category.FORMAT, Locale.FRANCE);
            final EngineExecutionResults results = execute(fixture, method);
            // These checks run after both afterEach and store closure, so cleanup must be idempotent.
            assertEquals(originalLocale, Locale.getDefault());
            assertEquals(Locale.JAPAN, Locale.getDefault(Locale.Category.DISPLAY));
            assertEquals(Locale.FRANCE, Locale.getDefault(Locale.Category.FORMAT));
            assertSame(savedBean, LocaleBeanUtilsBean.getLocaleBeanUtilsInstance());
            assertEquals(Locale.ITALY, savedBean.getDefaultLocale());
            assertSame(converter, savedBean.getLocaleConvertUtils().lookup(Integer.class, Locale.ITALY));
            assertTrue(savedBean.getLocaleConvertUtils().getApplyLocalized());
            return results;
        } finally {
            Locale.setDefault(originalLocale);
            Locale.setDefault(Locale.Category.DISPLAY, originalDisplayLocale);
            Locale.setDefault(Locale.Category.FORMAT, originalFormatLocale);
            LocaleBeanUtilsBean.setInstance(originalBean);
        }
    }

    /**
     * Preserves the ambient locale when no override is requested.
     */
    @Test
    void testAmbientLocale() {
        verifyRestoration(AmbientFixture.class, "test").testEvents().assertStatistics(statistics -> statistics.started(1).succeeded(1));
    }

    /**
     * Leaves state untouched when the annotation is invalid.
     */
    @Test
    void testInvalidConfiguration() {
        assertFailure(verifyRestoration(InvalidConfigurationFixture.class, "test"), "Invalid locale language tag: invalid_tag");
    }

    /**
     * Uses method configuration in preference to class configuration.
     */
    @Test
    void testMethodOverride() {
        verifyRestoration(MethodOverrideFixture.class, "test").testEvents().assertStatistics(statistics -> statistics.started(1).succeeded(1));
    }

    /**
     * Restores state after an aborted test.
     */
    @Test
    void testRestoreAfterAbort() {
        verifyRestoration(UsFixture.class, "aborts").testEvents().assertStatistics(statistics -> statistics.started(1).aborted(1));
    }

    /**
     * Restores state after an assertion failure.
     */
    @Test
    void testRestoreAfterFailure() {
        assertFailure(verifyRestoration(UsFixture.class, "fails"), "expected test failure");
    }

    /**
     * Restores state after user setup fails.
     */
    @Test
    void testRestoreAfterSetupFailure() {
        assertFailure(verifyRestoration(SetupFailureFixture.class, "test"), "expected setup failure");
    }

    /**
     * Restores English state after a successful test changes both resources.
     */
    @Test
    void testRestoreEnglishLocale() {
        verifyRestoration(UsFixture.class, "succeeds").testEvents().assertStatistics(statistics -> statistics.started(1).succeeded(1));
    }

    /**
     * Restores German state and honors configuration inherited from a superclass.
     */
    @Test
    @DefaultLocale("de-DE")
    void testRestoreGermanLocale() {
        verifyRestoration(InheritedFixture.class, "succeeds").testEvents().assertStatistics(statistics -> statistics.started(1).succeeded(1));
    }

    /**
     * Restores state when the requested locale already matches the ambient locale.
     */
    @Test
    @DefaultLocale("en-US")
    void testRestoreUsLocale() {
        verifyRestoration(UsFixture.class, "succeeds").testEvents().assertStatistics(statistics -> statistics.started(1).succeeded(1));
    }

    /**
     * Captures a previously uninitialized singleton before applying the test locale.
     */
    @Test
    @DefaultLocale("de-DE")
    void testUninitializedSingleton() {
        final Thread thread = Thread.currentThread();
        final ClassLoader originalClassLoader = thread.getContextClassLoader();
        try {
            thread.setContextClassLoader(new ClassLoader(originalClassLoader) { });
            execute(UsFixture.class, "succeeds").testEvents().assertStatistics(statistics -> statistics.started(1).succeeded(1));
            assertEquals(Locale.GERMANY, Locale.getDefault());
            assertEquals(Locale.GERMANY, LocaleBeanUtilsBean.getLocaleBeanUtilsInstance().getDefaultLocale());
        } finally {
            thread.setContextClassLoader(originalClassLoader);
        }
    }
}
