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

package org.apache.commons.beanutils2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/**
 * Test case for {@link ConvertingWrapDynaBean}.
 */
class ConvertingWrapDynaBeanTest {

    @Test
    void testSetConvertsSimpleProperty() {
        final TestBean bean = new TestBean();
        new ConvertingWrapDynaBean(bean).set("intProperty", "321");
        assertEquals(321, bean.getIntProperty());
    }

    @Test
    void testSetRejectsMappedName() {
        final TestBean bean = new TestBean();
        final DynaBean dynaBean = new ConvertingWrapDynaBean(bean);
        assertThrows(IllegalArgumentException.class, () -> dynaBean.set("mapProperty(Third Key)", "Third Value"));
        assertNull(bean.getMapProperty().get("Third Key"));
    }

    @Test
    void testSetRejectsNestedName() {
        final TestBean bean = new TestBean();
        final DynaBean dynaBean = new ConvertingWrapDynaBean(bean);
        assertThrows(IllegalArgumentException.class, () -> dynaBean.set("nested.stringProperty", "Changed"));
        assertEquals("This is a string", bean.getNested().getStringProperty());
    }

    @Test
    void testSetRejectsUnknownName() {
        final DynaBean dynaBean = new ConvertingWrapDynaBean(new TestBean());
        assertThrows(IllegalArgumentException.class, () -> dynaBean.set("unknownProperty", "Value"));
    }
}
