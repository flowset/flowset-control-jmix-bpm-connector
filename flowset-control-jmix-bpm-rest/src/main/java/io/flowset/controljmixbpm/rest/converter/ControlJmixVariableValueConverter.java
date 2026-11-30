/*
 * Copyright (c) Haulmont 2026. All Rights Reserved.
 * Use is subject to license terms.
 */

package io.flowset.controljmixbpm.rest.converter;

import io.flowset.controljmixbpm.rest.dto.JmixEntityItemValue;
import io.flowset.controljmixbpm.rest.dto.request.ControlRestVariable;
import io.flowset.controljmixbpm.rest.dto.response.VariableValueInfo;
import io.jmix.bpm.entity.FileDescription;
import io.jmix.core.Metadata;
import io.jmix.core.MetadataTools;
import io.jmix.core.UnconstrainedDataManager;
import io.jmix.core.entity.EntityValues;
import io.jmix.core.metamodel.model.MetaClass;
import io.jmix.core.metamodel.model.MetaProperty;
import org.flowable.common.engine.api.FlowableIllegalArgumentException;
import org.flowable.common.rest.variable.EngineRestVariable;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.ObjectMapper;

import java.text.ParseException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.stream.Collectors;

@Component("fsc_JmixVariableConverter")
public class ControlJmixVariableValueConverter {
    private static final Logger log = LoggerFactory.getLogger(ControlJmixVariableValueConverter.class);

    private final Metadata metadata;

    private final MetadataTools metadataTools;

    private final UnconstrainedDataManager dataManager;

    private final ObjectMapper objectMapper;

    public ControlJmixVariableValueConverter(Metadata metadata,
                                             MetadataTools metadataTools,
                                             UnconstrainedDataManager dataManager,
                                             ObjectMapper objectMapper) {
        this.metadata = metadata;
        this.metadataTools = metadataTools;
        this.dataManager = dataManager;
        this.objectMapper = objectMapper;
    }

    public VariableValueInfo createEntityVariableValueInfo(Object value) {
        VariableValueInfo variableValueInfo = new VariableValueInfo();
        variableValueInfo.setObjectTypeName(value != null ?
                value.getClass().getName() : null);

        variableValueInfo.setSerializationDataFormat(
                "application/json"
        );
        return variableValueInfo;
    }

    public VariableValueInfo createFileDescriptionVariableValueInfo(Object variableInstanceValue) {
        VariableValueInfo variableValueInfo = new VariableValueInfo();
        if (variableInstanceValue instanceof FileDescription fileDescription) {
            variableValueInfo.setFilename(fileDescription.getFileName());
        }
        return variableValueInfo;
    }

    public String serializeEntityList(List<?> list) {
        List<JmixEntityItemValue> result = list.stream()
                .map(entity -> {
                    JmixEntityItemValue value = new JmixEntityItemValue();
                    Object id = EntityValues.getId(entity);
                    value.setId(id != null ? id.toString() : null);
                    value.setInstanceName(metadataTools.getInstanceName(entity));

                    return value;
                })
                .collect(Collectors.toList());
        String jsonValue = null;
        try {
            jsonValue = objectMapper.writeValueAsString(result);
        } catch (JacksonException e) {
            log.error("Error on entity list serialization", e);
            jsonValue = e.getMessage();
        }
        return jsonValue;
    }

    /**
     * Loads the entity an entity variable refers to. The variable value is the JSON written for the entity
     * ({@link JmixEntityItemValue}), and the object type name of the value info is the entity class.
     *
     * @param restVariable the variable of the request
     * @return the entity, {@code null} if the variable has no value
     */
    @Nullable
    public Object toEntity(EngineRestVariable restVariable) {
        Object value = restVariable.getValue();
        if (value == null) {
            return null;
        }
        JavaType itemType = objectMapper.getTypeFactory().constructType(JmixEntityItemValue.class);
        JmixEntityItemValue item = readValue(restVariable, value, itemType);
        MetaClass metaClass = getEntityMetaClass(restVariable);

        return loadEntity(restVariable, metaClass, item);
    }

    /**
     * Loads the entities an entity list variable refers to. The variable value is the JSON array written for the
     * list, and the object type name of the value info is the class of its entities.
     *
     * @param restVariable the variable of the request
     * @return the entities in the order of the value, {@code null} if the variable has no value
     */
    @Nullable
    public List<Object> toEntityList(EngineRestVariable restVariable) {
        Object value = restVariable.getValue();
        if (value == null) {
            return null;
        }
        JavaType listType = objectMapper.getTypeFactory()
                .constructCollectionType(List.class, JmixEntityItemValue.class);
        List<JmixEntityItemValue> items = readValue(restVariable, value, listType);

        List<Object> entities = new ArrayList<>();
        if (items.isEmpty()) {
            return entities;
        }
        MetaClass metaClass = getEntityMetaClass(restVariable);
        for (JmixEntityItemValue item : items) {
            Object entity = loadEntity(restVariable, metaClass, item);
            entities.add(entity);
        }
        return entities;
    }

    /**
     * Creates the file a file description variable holds. The variable value is the file content in Base64, and the
     * value info has the file name.
     *
     * @param restVariable the variable of the request
     * @return the file, {@code null} if the variable has no value
     */
    @Nullable
    public FileDescription toFileDescription(EngineRestVariable restVariable) {
        Object value = restVariable.getValue();
        if (value == null) {
            return null;
        }
        VariableValueInfo valueInfo = getValueInfo(restVariable);
        if (valueInfo == null || valueInfo.getFilename() == null) {
            throw new FlowableIllegalArgumentException(
                    "File name is required for variable '" + restVariable.getName() + "'");
        }
        if (!(value instanceof String encodedContent)) {
            throw new FlowableIllegalArgumentException(
                    "Value of variable '" + restVariable.getName() + "' must be the file content in Base64");
        }

        byte[] content;
        try {
            content = Base64.getDecoder().decode(encodedContent);
        } catch (IllegalArgumentException e) {
            throw new FlowableIllegalArgumentException(
                    "Value of variable '" + restVariable.getName() + "' must be the file content in Base64", e);
        }

        FileDescription fileDescription = metadata.create(FileDescription.class);
        fileDescription.setFileName(valueInfo.getFilename());
        fileDescription.setFileContent(content);
        return fileDescription;
    }

    @Nullable
    protected VariableValueInfo getValueInfo(EngineRestVariable restVariable) {
        if (restVariable instanceof ControlRestVariable controlRestVariable) {
            return controlRestVariable.getValueInfo();
        }
        return null;
    }

    protected <T> T readValue(EngineRestVariable restVariable, Object value, JavaType type) {
        try {
            if (value instanceof String json) {
                return objectMapper.readValue(json, type);
            }
            return objectMapper.convertValue(value, type);
        } catch (JacksonException | IllegalArgumentException e) {
            throw new FlowableIllegalArgumentException(
                    "Value of variable '" + restVariable.getName() + "' cannot be read: " + e.getMessage(), e);
        }
    }

    protected MetaClass getEntityMetaClass(EngineRestVariable restVariable) {
        VariableValueInfo valueInfo = getValueInfo(restVariable);
        String objectTypeName = valueInfo != null ? valueInfo.getObjectTypeName() : null;
        if (objectTypeName == null) {
            throw new FlowableIllegalArgumentException(
                    "Object type name is required for variable '" + restVariable.getName() + "'");
        }
        for (MetaClass metaClass : metadata.getClasses()) {
            if (objectTypeName.equals(metaClass.getJavaClass().getName())) {
                return metaClass;
            }
        }
        throw new FlowableIllegalArgumentException("Entity class '" + objectTypeName + "' of variable '"
                + restVariable.getName() + "' is not found");
    }

    protected Object loadEntity(EngineRestVariable restVariable, MetaClass metaClass, JmixEntityItemValue item) {
        String entityId = item.getId();
        MetaProperty primaryKeyProperty = metadataTools.getPrimaryKeyProperty(metaClass);
        if (entityId == null || primaryKeyProperty == null || !primaryKeyProperty.getRange().isDatatype()) {
            throw new FlowableIllegalArgumentException("Entity id of variable '" + restVariable.getName()
                    + "' cannot be determined");
        }

        Object id;
        try {
            id = primaryKeyProperty.getRange().asDatatype().parse(entityId);
        } catch (ParseException e) {
            throw new FlowableIllegalArgumentException("Entity id '" + entityId + "' of variable '"
                    + restVariable.getName() + "' cannot be parsed", e);
        }
        if (id == null) {
            throw new FlowableIllegalArgumentException("Entity id of variable '" + restVariable.getName()
                    + "' cannot be determined");
        }

        Object entity = dataManager.load(metaClass.getJavaClass())
                .id(id)
                .optional()
                .orElse(null);
        if (entity == null) {
            throw new FlowableIllegalArgumentException("Entity '" + metaClass.getName() + "' with id '" + entityId
                    + "' of variable '" + restVariable.getName() + "' is not found");
        }
        return entity;
    }
}
