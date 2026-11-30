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

import java.util.IllformedLocaleException;
import java.util.Locale;

import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionConfigurationException;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.platform.commons.support.AnnotationSupport;

/**
 * Isolates locale BeanUtils state for tests annotated with {@link IsolatedLocaleBeanUtils}.
 */
public final class LocaleBeanUtilsExtension implements BeforeEachCallback, AfterEachCallback {

    /**
     * Captures state before any locale change, including a lazily initialized singleton.
     */
    private static final class State implements AutoCloseable {

        /**
         * The original default locale.
         */
        private final Locale locale = Locale.getDefault();

        /**
         * The original display locale.
         */
        private final Locale displayLocale = Locale.getDefault(Locale.Category.DISPLAY);

        /**
         * The original formatting locale.
         */
        private final Locale formatLocale = Locale.getDefault(Locale.Category.FORMAT);

        /**
         * The class loader whose singleton is being isolated.
         */
        private final ClassLoader classLoader = Thread.currentThread().getContextClassLoader();

        /**
         * The original singleton, captured before the locale changes.
         */
        private LocaleBeanUtilsBean bean = LocaleBeanUtilsBean.getLocaleBeanUtilsInstance();

        /**
         * Whether restoration has completed.
         */
        private boolean closed;

        @Override
        public void close() {
            if (closed) {
                return;
            }
            final Thread thread = Thread.currentThread();
            final ClassLoader currentClassLoader = thread.getContextClassLoader();
            try {
                thread.setContextClassLoader(classLoader);
                try {
                    Locale.setDefault(locale);
                    Locale.setDefault(Locale.Category.DISPLAY, displayLocale);
                    Locale.setDefault(Locale.Category.FORMAT, formatLocale);
                } finally {
                    LocaleBeanUtilsBean.setInstance(bean);
                }
            } finally {
                thread.setContextClassLoader(currentClassLoader);
            }
            closed = true;
            bean = null;
        }
    }

    /**
     * The namespace for snapshots scoped to individual test invocations.
     */
    private static final ExtensionContext.Namespace NAMESPACE = ExtensionContext.Namespace.create(LocaleBeanUtilsExtension.class);

    /**
     * Finds the nearest method, class, inherited, or enclosing annotation.
     *
     * @param context The test context.
     * @return The isolation configuration.
     * @throws ExtensionConfigurationException If no configuration is present.
     */
    private static IsolatedLocaleBeanUtils configuration(final ExtensionContext context) {
        for (ExtensionContext current = context; current != null; current = current.getParent().orElse(null)) {
            final IsolatedLocaleBeanUtils annotation = AnnotationSupport.findAnnotation(current.getElement(), IsolatedLocaleBeanUtils.class).orElse(null);
            if (annotation != null) {
                return annotation;
            }
        }
        throw new ExtensionConfigurationException("LocaleBeanUtilsExtension requires @IsolatedLocaleBeanUtils");
    }

    @Override
    public void afterEach(final ExtensionContext context) {
        final State state = context.getStore(NAMESPACE).get(State.class, State.class);
        if (state != null) {
            state.close();
        }
    }

    @Override
    public void beforeEach(final ExtensionContext context) {
        final String languageTag = configuration(context).value();
        final Locale locale;
        try {
            locale = languageTag.isEmpty() ? null : new Locale.Builder().setLanguageTag(languageTag).build();
        } catch (final IllformedLocaleException e) {
            throw new ExtensionConfigurationException("Invalid locale language tag: " + languageTag, e);
        }
        // Store first so context closure can restore state even if setup fails.
        context.getStore(NAMESPACE).put(State.class, new State());
        if (locale != null) {
            Locale.setDefault(locale);
        }
        LocaleBeanUtilsBean.setInstance(new LocaleBeanUtilsBean());
    }
}
