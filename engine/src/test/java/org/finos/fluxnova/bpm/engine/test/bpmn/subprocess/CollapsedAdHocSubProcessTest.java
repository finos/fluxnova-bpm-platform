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
package org.finos.fluxnova.bpm.engine.test.bpmn.subprocess;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import org.finos.fluxnova.bpm.engine.ParseException;
import org.finos.fluxnova.bpm.engine.Problem;
import org.finos.fluxnova.bpm.engine.runtime.ProcessInstance;
import org.finos.fluxnova.bpm.engine.task.Task;
import org.finos.fluxnova.bpm.engine.test.util.PluggableProcessEngineTest;
import org.finos.fluxnova.bpm.model.bpmn.Bpmn;
import org.finos.fluxnova.bpm.model.bpmn.BpmnModelInstance;
import org.junit.jupiter.api.Test;

public class CollapsedAdHocSubProcessTest extends PluggableProcessEngineTest {

  private static final String COLLAPSED_AD_HOC_PROCESS =
      "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
      + "<bpmn:definitions xmlns:bpmn=\"http://www.omg.org/spec/BPMN/20100524/MODEL\"\n"
      + "  xmlns:bpmndi=\"http://www.omg.org/spec/BPMN/20100524/DI\"\n"
      + "  xmlns:dc=\"http://www.omg.org/spec/DD/20100524/DC\"\n"
      + "  xmlns:di=\"http://www.omg.org/spec/DD/20100524/DI\"\n"
      + "  xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\n"
      + "  xmlns:fluxnova=\"http://fluxnova.finos.org/schema/1.0/bpmn\"\n"
      + "  id=\"Definitions_1\" targetNamespace=\"http://bpmn.io/schema/bpmn\">\n"
      + "  <bpmn:process id=\"collapsedAdHocProcess\" isExecutable=\"true\" fluxnova:historyTimeToLive=\"180\">\n"
      + "    <bpmn:startEvent id=\"StartEvent_1\">\n"
      + "      <bpmn:outgoing>Flow_1</bpmn:outgoing>\n"
      + "    </bpmn:startEvent>\n"
      + "    <bpmn:adHocSubProcess id=\"Activity_AdHoc\" name=\"Test\" cancelRemainingInstances=\"true\">\n"
      + "      <bpmn:extensionElements>\n"
      + "        <fluxnova:properties>\n"
      + "          <fluxnova:property name=\"activeTasksCollection\" value=\"UT1\" />\n"
      + "        </fluxnova:properties>\n"
      + "      </bpmn:extensionElements>\n"
      + "      <bpmn:incoming>Flow_1</bpmn:incoming>\n"
      + "      <bpmn:outgoing>Flow_2</bpmn:outgoing>\n"
      + "      <bpmn:userTask id=\"UT1\" name=\"UT1\">\n"
      + "        <bpmn:outgoing>Flow_Inner_1</bpmn:outgoing>\n"
      + "      </bpmn:userTask>\n"
      + "      <bpmn:userTask id=\"UT2\" name=\"UT2\">\n"
      + "        <bpmn:incoming>Flow_Inner_1</bpmn:incoming>\n"
      + "      </bpmn:userTask>\n"
      + "      <bpmn:sequenceFlow id=\"Flow_Inner_1\" sourceRef=\"UT1\" targetRef=\"UT2\" />\n"
      + "      <bpmn:completionCondition xsi:type=\"bpmn:tFormalExpression\">${approved == true}</bpmn:completionCondition>\n"
      + "    </bpmn:adHocSubProcess>\n"
      + "    <bpmn:sequenceFlow id=\"Flow_1\" sourceRef=\"StartEvent_1\" targetRef=\"Activity_AdHoc\" />\n"
      + "    <bpmn:endEvent id=\"EndEvent_1\">\n"
      + "      <bpmn:incoming>Flow_2</bpmn:incoming>\n"
      + "    </bpmn:endEvent>\n"
      + "    <bpmn:sequenceFlow id=\"Flow_2\" sourceRef=\"Activity_AdHoc\" targetRef=\"EndEvent_1\" />\n"
      + "  </bpmn:process>\n"
      + "  <bpmndi:BPMNDiagram id=\"BPMNDiagram_1\">\n"
      + "    <bpmndi:BPMNPlane id=\"BPMNPlane_1\" bpmnElement=\"collapsedAdHocProcess\">\n"
      + "      <bpmndi:BPMNShape id=\"StartEvent_1_di\" bpmnElement=\"StartEvent_1\">\n"
      + "        <dc:Bounds x=\"150\" y=\"100\" width=\"36\" height=\"36\" />\n"
      + "      </bpmndi:BPMNShape>\n"
      + "      <bpmndi:BPMNShape id=\"Activity_AdHoc_di\" bpmnElement=\"Activity_AdHoc\" isExpanded=\"false\">\n"
      + "        <dc:Bounds x=\"250\" y=\"78\" width=\"100\" height=\"80\" />\n"
      + "      </bpmndi:BPMNShape>\n"
      + "      <bpmndi:BPMNShape id=\"EndEvent_1_di\" bpmnElement=\"EndEvent_1\">\n"
      + "        <dc:Bounds x=\"420\" y=\"100\" width=\"36\" height=\"36\" />\n"
      + "      </bpmndi:BPMNShape>\n"
      + "      <bpmndi:BPMNEdge id=\"Flow_1_di\" bpmnElement=\"Flow_1\">\n"
      + "        <di:waypoint x=\"186\" y=\"118\" />\n"
      + "        <di:waypoint x=\"250\" y=\"118\" />\n"
      + "      </bpmndi:BPMNEdge>\n"
      + "      <bpmndi:BPMNEdge id=\"Flow_2_di\" bpmnElement=\"Flow_2\">\n"
      + "        <di:waypoint x=\"350\" y=\"118\" />\n"
      + "        <di:waypoint x=\"420\" y=\"118\" />\n"
      + "      </bpmndi:BPMNEdge>\n"
      + "    </bpmndi:BPMNPlane>\n"
      + "  </bpmndi:BPMNDiagram>\n"
      + "  <bpmndi:BPMNDiagram id=\"BPMNDiagram_2\">\n"
      + "    <bpmndi:BPMNPlane id=\"BPMNPlane_2\" bpmnElement=\"Activity_AdHoc\">\n"
      + "      <bpmndi:BPMNShape id=\"UT1_di\" bpmnElement=\"UT1\">\n"
      + "        <dc:Bounds x=\"180\" y=\"100\" width=\"100\" height=\"80\" />\n"
      + "      </bpmndi:BPMNShape>\n"
      + "      <bpmndi:BPMNShape id=\"UT2_di\" bpmnElement=\"UT2\">\n"
      + "        <dc:Bounds x=\"340\" y=\"100\" width=\"100\" height=\"80\" />\n"
      + "      </bpmndi:BPMNShape>\n"
      + "      <bpmndi:BPMNEdge id=\"Flow_Inner_1_di\" bpmnElement=\"Flow_Inner_1\">\n"
      + "        <di:waypoint x=\"280\" y=\"140\" />\n"
      + "        <di:waypoint x=\"340\" y=\"140\" />\n"
      + "      </bpmndi:BPMNEdge>\n"
      + "    </bpmndi:BPMNPlane>\n"
      + "  </bpmndi:BPMNDiagram>\n"
      + "</bpmn:definitions>\n";

  private static final String COLLAPSED_AD_HOC_WITH_INNER_START_EVENT =
      "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
      + "<bpmn:definitions xmlns:bpmn=\"http://www.omg.org/spec/BPMN/20100524/MODEL\"\n"
      + "  xmlns:bpmndi=\"http://www.omg.org/spec/BPMN/20100524/DI\"\n"
      + "  xmlns:dc=\"http://www.omg.org/spec/DD/20100524/DC\"\n"
      + "  xmlns:di=\"http://www.omg.org/spec/DD/20100524/DI\"\n"
      + "  xmlns:fluxnova=\"http://fluxnova.finos.org/schema/1.0/bpmn\"\n"
      + "  id=\"Definitions_1\" targetNamespace=\"http://bpmn.io/schema/bpmn\">\n"
      + "  <bpmn:process id=\"invalidAdHocProcess\" isExecutable=\"true\" fluxnova:historyTimeToLive=\"180\">\n"
      + "    <bpmn:startEvent id=\"StartEvent_Outer\" />\n"
      + "    <bpmn:sequenceFlow id=\"Flow_1\" sourceRef=\"StartEvent_Outer\" targetRef=\"Activity_AdHoc\" />\n"
      + "    <bpmn:adHocSubProcess id=\"Activity_AdHoc\" name=\"Test\">\n"
      + "      <bpmn:extensionElements>\n"
      + "        <fluxnova:properties>\n"
      + "          <fluxnova:property name=\"activeTasksCollection\" value=\"UT1\" />\n"
      + "        </fluxnova:properties>\n"
      + "      </bpmn:extensionElements>\n"
      + "      <bpmn:startEvent id=\"Start_Inner\" />\n"
      + "      <bpmn:sequenceFlow id=\"Flow_Inner_0\" sourceRef=\"Start_Inner\" targetRef=\"UT1\" />\n"
      + "      <bpmn:userTask id=\"UT1\" name=\"UT1\" />\n"
      + "    </bpmn:adHocSubProcess>\n"
      + "    <bpmn:sequenceFlow id=\"Flow_2\" sourceRef=\"Activity_AdHoc\" targetRef=\"EndEvent_Outer\" />\n"
      + "    <bpmn:endEvent id=\"EndEvent_Outer\" />\n"
      + "  </bpmn:process>\n"
      + "  <bpmndi:BPMNDiagram id=\"BPMNDiagram_1\">\n"
      + "    <bpmndi:BPMNPlane id=\"BPMNPlane_1\" bpmnElement=\"invalidAdHocProcess\">\n"
      + "      <bpmndi:BPMNShape id=\"Activity_AdHoc_di\" bpmnElement=\"Activity_AdHoc\" isExpanded=\"false\">\n"
      + "        <dc:Bounds x=\"250\" y=\"78\" width=\"100\" height=\"80\" />\n"
      + "      </bpmndi:BPMNShape>\n"
      + "    </bpmndi:BPMNPlane>\n"
      + "  </bpmndi:BPMNDiagram>\n"
      + "  <bpmndi:BPMNDiagram id=\"BPMNDiagram_2\">\n"
      + "    <bpmndi:BPMNPlane id=\"BPMNPlane_2\" bpmnElement=\"Activity_AdHoc\">\n"
      + "      <bpmndi:BPMNShape id=\"Start_Inner_di\" bpmnElement=\"Start_Inner\">\n"
      + "        <dc:Bounds x=\"120\" y=\"122\" width=\"36\" height=\"36\" />\n"
      + "      </bpmndi:BPMNShape>\n"
      + "      <bpmndi:BPMNShape id=\"UT1_di\" bpmnElement=\"UT1\">\n"
      + "        <dc:Bounds x=\"200\" y=\"100\" width=\"100\" height=\"80\" />\n"
      + "      </bpmndi:BPMNShape>\n"
      + "      <bpmndi:BPMNEdge id=\"Flow_Inner_0_di\" bpmnElement=\"Flow_Inner_0\">\n"
      + "        <di:waypoint x=\"156\" y=\"140\" />\n"
      + "        <di:waypoint x=\"200\" y=\"140\" />\n"
      + "      </bpmndi:BPMNEdge>\n"
      + "    </bpmndi:BPMNPlane>\n"
      + "  </bpmndi:BPMNDiagram>\n"
      + "</bpmn:definitions>\n";

  @Test
  public void shouldDeployAndExecuteCollapsedAdHocSubProcess() {
    BpmnModelInstance modelInstance = Bpmn.readModelFromStream(
        new ByteArrayInputStream(COLLAPSED_AD_HOC_PROCESS.getBytes(StandardCharsets.UTF_8)));
    Bpmn.validateModel(modelInstance);

    testRule.deploy(repositoryService.createDeployment()
        .addString("collapsedAdHoc.bpmn", COLLAPSED_AD_HOC_PROCESS));

    ProcessInstance processInstance = runtimeService.startProcessInstanceByKey(
        "collapsedAdHocProcess", Collections.singletonMap("approved", false));

    Task ut1 = taskService.createTaskQuery()
        .processInstanceId(processInstance.getId())
        .taskDefinitionKey("UT1")
        .singleResult();
    assertThat(ut1).isNotNull();
    assertThat(taskService.createTaskQuery()
        .processInstanceId(processInstance.getId())
        .taskDefinitionKey("UT2")
        .singleResult()).isNull();

    taskService.complete(ut1.getId(), Collections.singletonMap("approved", false));

    Task ut2 = taskService.createTaskQuery()
        .processInstanceId(processInstance.getId())
        .taskDefinitionKey("UT2")
        .singleResult();
    assertThat(ut2).isNotNull();

    taskService.complete(ut2.getId(), Collections.singletonMap("approved", true));

    assertThat(runtimeService.createProcessInstanceQuery()
        .processInstanceId(processInstance.getId())
        .count()).isZero();
  }

  @Test
  public void shouldRejectStartEventInsideAdHocSubProcess() {
    ParseException parseException = assertThrows(ParseException.class, () ->
        testRule.deploy(repositoryService.createDeployment()
            .addString("invalidCollapsedAdHoc.bpmn", COLLAPSED_AD_HOC_WITH_INNER_START_EVENT)));

    List<Problem> errors = parseException.getResorceReports().get(0).getErrors();
    assertThat(errors).hasSize(1);
    assertThat(errors.get(0).getMessage())
        .contains("startEvent is not allowed inside adHocSubProcess");
    assertThat(errors.get(0).getMainElementId()).isEqualTo("Start_Inner");
  }
}
