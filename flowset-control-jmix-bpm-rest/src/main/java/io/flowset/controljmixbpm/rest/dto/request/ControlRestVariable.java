/*
 * Copyright (c) Haulmont 2026. All Rights Reserved.
 * Use is subject to license terms.
 */

package io.flowset.controljmixbpm.rest.dto.request;

import io.flowset.controljmixbpm.rest.dto.response.VariableValueInfo;
import org.flowable.rest.service.api.engine.variable.RestVariable;

/**
 * Extends Flowable's {@link RestVariable} with the value info of an entity, entity list or file description
 * variable, which is needed to build the variable value.
 */
public class ControlRestVariable extends RestVariable {

    protected VariableValueInfo valueInfo;

    public VariableValueInfo getValueInfo() {
        return valueInfo;
    }

    public void setValueInfo(VariableValueInfo valueInfo) {
        this.valueInfo = valueInfo;
    }
}
