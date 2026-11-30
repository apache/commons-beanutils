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

import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;

/**
 * Gives each test a fresh locale BeanUtils instance and restores the original instance and default locales afterward.
 *
 * <p>
 * An optional language tag changes the default locale before the fresh instance is created. Method annotations override class annotations.
 * Participating Jupiter tests lock both the JVM locale and the BeanUtils singleton; other tests that access these resources must use the same locks
 * if parallel execution is enabled.
 * </p>
 */
@Inherited
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD, ElementType.ANNOTATION_TYPE})
@ExtendWith(LocaleBeanUtilsExtension.class)
@ResourceLock(Resources.LOCALE)
@ResourceLock("org.apache.commons.beanutils.locale.LocaleBeanUtilsBean")
public @interface IsolatedLocaleBeanUtils {

    /**
     * Gets the language tag to apply for the test, or an empty string to keep the current default locale.
     *
     * @return The language tag, or an empty string.
     */
    String value() default "";
}
