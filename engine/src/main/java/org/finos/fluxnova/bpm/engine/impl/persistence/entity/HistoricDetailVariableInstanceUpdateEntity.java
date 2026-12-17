/*
 * Copyright Camunda Services GmbH and/or licensed to Camunda Services GmbH
 * under one or more contributor license agreements. See the NOTICE file
 * distributed with this work for additional information regarding copyright
 * ownership. Camunda licenses this file to you under the Apache License,
 * Version 2.0; you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.finos.fluxnova.bpm.engine.impl.persistence.entity;

import java.util.Date;

import org.finos.fluxnova.bpm.engine.history.HistoricVariableUpdate;
import org.finos.fluxnova.bpm.engine.impl.ProcessEngineLogger;
import org.finos.fluxnova.bpm.engine.impl.context.Context;
import org.finos.fluxnova.bpm.engine.impl.db.DbEntityLifecycleAware;
import org.finos.fluxnova.bpm.engine.impl.db.EnginePersistenceLogger;
import org.finos.fluxnova.bpm.engine.impl.db.entitymanager.DbEntityManager;
import org.finos.fluxnova.bpm.engine.impl.history.event.HistoricVariableUpdateEventEntity;
import org.finos.fluxnova.bpm.engine.impl.persistence.entity.util.ByteArrayField;
import org.finos.fluxnova.bpm.engine.impl.persistence.entity.util.TypedValueField;
import org.finos.fluxnova.bpm.engine.impl.variable.VariableInterceptorUtil;
import org.finos.fluxnova.bpm.engine.impl.variable.serializer.TypedValueSerializer;
import org.finos.fluxnova.bpm.engine.impl.variable.serializer.ValueFields;
import org.finos.fluxnova.bpm.engine.repository.ResourceTypes;
import org.finos.fluxnova.bpm.engine.variable.impl.value.AbstractTypedValue;
import org.finos.fluxnova.bpm.engine.variable.impl.value.FileValueImpl;
import org.finos.fluxnova.bpm.engine.variable.value.TypedValue;


/**
 * @author Tom Baeyens
 */
public class HistoricDetailVariableInstanceUpdateEntity extends HistoricVariableUpdateEventEntity implements ValueFields, HistoricVariableUpdate, DbEntityLifecycleAware {

  private static final long serialVersionUID = 1L;
  protected static final EnginePersistenceLogger LOG = ProcessEngineLogger.PERSISTENCE_LOGGER;

  protected TypedValueField typedValueField = new TypedValueField(this, false);

  protected ByteArrayField byteArrayField = new ByteArrayField(this, ResourceTypes.HISTORY);

  public Object getValue() {
    TypedValue typedValue = getTypedValue(true);
    return typedValue != null ? typedValue.getValue() : null;
  }

  public TypedValue getTypedValue() {
    return getTypedValue(true);
  }

  public TypedValue getTypedValue(boolean deserializeValue) {
    TypedValue value = typedValueField.getTypedValue(deserializeValue, false);
    if (restricted) {
      applyRestricted(value);
    }
    return VariableInterceptorUtil.interceptGetHistoricVariableUpdate(this, value);
  }

  protected void applyRestricted(TypedValue value) {
    if (value instanceof AbstractTypedValue<?>) {
      ((AbstractTypedValue<?>) value).setRestricted(true);
    } else if (value instanceof FileValueImpl) {
      ((FileValueImpl) value).setRestricted(true);
    }
  }

  @Override
  public void delete() {

    DbEntityManager dbEntityManger = Context
        .getCommandContext()
        .getDbEntityManager();

    dbEntityManger.delete(this);

    byteArrayField.deleteByteArrayValue();
  }

  public TypedValueSerializer<?> getSerializer() {
    return typedValueField.getSerializer();
  }

  public String getErrorMessage() {
    return typedValueField.getErrorMessage();
  }

  @Override
  public void setByteArrayId(String id) {
    byteArrayField.setByteArrayId(id);
  }

  @Override
  public String getSerializerName() {
    return typedValueField.getSerializerName();
  }
  @Override
  public void setSerializerName(String serializerName) {
    typedValueField.setSerializerName(serializerName);
  }

  public String getByteArrayValueId() {
    return byteArrayField.getByteArrayId();
  }

  public byte[] getByteArrayValue() {
    return byteArrayField.getByteArrayValue();
  }

  public void setByteArrayValue(byte[] bytes) {
    byteArrayField.setByteArrayValue(bytes);
  }

  public String getName() {
    return getVariableName();
  }

  // entity lifecycle /////////////////////////////////////////////////////////

  public void postLoad() {
    // make sure the serializer is initialized
    typedValueField.postLoad();
  }

  // getters and setters //////////////////////////////////////////////////////

  public String getTypeName() {
    return typedValueField.getTypeName();
  }

  public String getVariableTypeName() {
    return getTypeName();
  }

  public Date getTime() {
    return timestamp;
  }

  @Override
  public String toString() {
    return this.getClass().getSimpleName()
           + "[variableName=" + variableName
           + ", variableInstanceId=" + variableInstanceId
           + ", revision=" + revision
           + ", serializerName=" + serializerName
           + ", longValue=" + longValue
           + ", doubleValue=" + doubleValue
           + ", textValue=" + textValue
           + ", textValue2=" + textValue2
           + ", byteArrayId=" + byteArrayId
           + ", activityInstanceId=" + activityInstanceId
           + ", eventType=" + eventType
           + ", executionId=" + executionId
           + ", id=" + id
           + ", processDefinitionId=" + processDefinitionId
           + ", processInstanceId=" + processInstanceId
           + ", taskId=" + taskId
           + ", timestamp=" + timestamp
           + "]";
  }

}
