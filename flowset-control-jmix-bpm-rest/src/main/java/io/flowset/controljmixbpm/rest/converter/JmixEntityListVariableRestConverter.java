/*
 * Copyright (c) Haulmont 2026. All Rights Reserved.
 * Use is subject to license terms.
 */

package io.flowset.controljmixbpm.rest.converter;

import org.flowable.common.rest.variable.EngineRestVariable;
import org.flowable.common.rest.variable.RestVariableConverter;
import org.springframework.stereotype.Component;

/**
 * Builds the value of an entity list variable from a request. It takes no part in writing responses: Flowable picks
 * a converter for a response by the Java type of the value, and a converter for {@code List} would also take lists
 * that are not entity lists. {@link ControlRestResponseFactory} writes an entity list into a response.
 */
@Component("fsc_JmixEntityListVariableRestConverter")
public class JmixEntityListVariableRestConverter implements RestVariableConverter {

    private final ControlJmixVariableValueConverter jmixVariableValueConverter;

    public JmixEntityListVariableRestConverter(ControlJmixVariableValueConverter jmixVariableValueConverter) {
        this.jmixVariableValueConverter = jmixVariableValueConverter;
    }

    @Override
    public String getRestTypeName() {
        return ControlRestResponseFactory.JMIX_ENTITY_LIST_TYPE;
    }

    @Override
    public Class<?> getVariableType() {
        return EntityListValue.class;
    }

    @Override
    public Object getVariableValue(EngineRestVariable result) {
        return jmixVariableValueConverter.toEntityList(result);
    }

    @Override
    public void convertVariableValue(Object variableValue, EngineRestVariable result) {
    }

    /**
     * A type no variable value has, so that this converter is never picked for a response.
     */
    private static final class EntityListValue {
    }
}
