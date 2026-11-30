/*
 * Copyright (c) Haulmont 2026. All Rights Reserved.
 * Use is subject to license terms.
 */

package io.flowset.controljmixbpm.rest.dto.request;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.annotation.JsonTypeInfo.Id;
import org.flowable.rest.service.api.engine.variable.RestVariable;
import org.flowable.rest.service.api.runtime.process.ProcessInstanceCreateRequest;

import java.util.List;

/**
 * Extends Flowable's {@link ProcessInstanceCreateRequest} with the id of the start event to begin the instance at.
 * Its variables are read as {@link ControlRestVariable}, so they can carry a value info.
 */
public class ControlProcessInstanceCreateRequest extends ProcessInstanceCreateRequest {

    protected String startEventId;

    public String getStartEventId() {
        return startEventId;
    }

    public void setStartEventId(String startEventId) {
        this.startEventId = startEventId;
    }

    @Override
    @JsonTypeInfo(use = Id.CLASS, defaultImpl = ControlRestVariable.class)
    public List<RestVariable> getVariables() {
        return super.getVariables();
    }
}
