/*
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not
 * use this file except in compliance with the License. You may obtain a copy of
 * the License at http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations under
 * the License.
 */
package org.finos.fluxnova.bpm.engine.test.bpmn.parse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

import org.finos.fluxnova.bpm.engine.ParseException;
import org.finos.fluxnova.bpm.engine.ProcessEngine;
import org.finos.fluxnova.bpm.engine.ProcessEngineConfiguration;
import org.finos.fluxnova.bpm.engine.impl.bpmn.behavior.ExternalTaskActivityBehavior;
import org.finos.fluxnova.bpm.engine.impl.bpmn.behavior.MailActivityBehavior;
import org.finos.fluxnova.bpm.engine.impl.bpmn.behavior.ShellActivityBehavior;
import org.finos.fluxnova.bpm.engine.impl.bpmn.parser.AbstractBpmnParseListener;
import org.finos.fluxnova.bpm.engine.impl.cfg.ProcessEngineConfigurationImpl;
import org.finos.fluxnova.bpm.engine.impl.persistence.entity.ProcessDefinitionEntity;
import org.finos.fluxnova.bpm.engine.impl.pvm.delegate.ActivityBehavior;
import org.finos.fluxnova.bpm.engine.impl.pvm.delegate.ActivityExecution;
import org.finos.fluxnova.bpm.engine.impl.pvm.process.ActivityImpl;
import org.finos.fluxnova.bpm.engine.impl.pvm.process.ScopeImpl;
import org.finos.fluxnova.bpm.engine.impl.util.xml.Element;
import org.finos.fluxnova.bpm.engine.impl.bpmn.parser.BpmnParseListener;
import org.finos.fluxnova.bpm.engine.repository.Deployment;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * Verifies the {@link ProcessEngineConfigurationImpl#getCustomServiceTaskTypes()}
 * extension point of the BPMN parser. Uses dedicated in-memory engines so the shared
 * test engine configuration is not modified.
 */
public class CustomServiceTaskTypeTest {

  protected static final String RESOURCE_PREFIX = "org/finos/fluxnova/bpm/engine/test/bpmn/parse/CustomServiceTaskTypeTest.";

  protected ProcessEngine processEngine;

  /** Behavior set by the test listener. */
  public static class TestBehavior implements ActivityBehavior {
    @Override
    public void execute(ActivityExecution execution) throws Exception {
      // not executed in these tests
    }
  }

  /** Plays the role of a plugin's parse listener. */
  public static class TestParseListener extends AbstractBpmnParseListener {
    public static final TestBehavior BEHAVIOR = new TestBehavior();

    @Override
    public void parseServiceTask(Element serviceTaskElement, ScopeImpl scope, ActivityImpl activity) {
      // only claim tasks the parser left without a behavior (i.e. registered custom types),
      // so built-in types like mail/shell/external keep their own behavior
      if (activity.getActivityBehavior() == null) {
        activity.setActivityBehavior(BEHAVIOR);
      }
    }
  }

  protected ProcessEngine buildEngine(boolean withListener, String... customTypes) {
    ProcessEngineConfigurationImpl configuration = (ProcessEngineConfigurationImpl) ProcessEngineConfiguration
        .createStandaloneInMemProcessEngineConfiguration();
    configuration.setProcessEngineName("customServiceTaskTypes-" + UUID.randomUUID());
    configuration.setJdbcUrl("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=1000");
    configuration.setDatabaseSchemaUpdate(ProcessEngineConfiguration.DB_SCHEMA_UPDATE_CREATE_DROP);
    configuration.setJobExecutorActivate(false);
    configuration.setCustomServiceTaskTypes(new HashSet<>(Arrays.asList(customTypes)));
    if (withListener) {
      // must be mutable: the engine appends its own listeners during init
      List<BpmnParseListener> postParseListeners = new ArrayList<>();
      postParseListeners.add(new TestParseListener());
      configuration.setCustomPostBPMNParseListeners(postParseListeners);
    }
    processEngine = configuration.buildProcessEngine();
    return processEngine;
  }

  @AfterEach
  public void closeEngine() {
    if (processEngine != null) {
      processEngine.close();
    }
  }

  protected ProcessDefinitionEntity deploy(String resourceSuffix, String processKey) {
    ProcessEngine engine = processEngine;
    Deployment deployment = engine.getRepositoryService().createDeployment()
        .addClasspathResource(RESOURCE_PREFIX + resourceSuffix).deploy();
    String definitionId = engine.getRepositoryService().createProcessDefinitionQuery()
        .deploymentId(deployment.getId()).processDefinitionKey(processKey).singleResult().getId();
    ProcessEngineConfigurationImpl configuration = (ProcessEngineConfigurationImpl) engine.getProcessEngineConfiguration();
    return configuration.getCommandExecutorTxRequired().execute(commandContext ->
        configuration.getDeploymentCache().findDeployedProcessDefinitionById(definitionId));
  }

  @Test
  public void testRegisteredCustomTypeGetsBehaviorFromListener() {
    buildEngine(true, "my-custom");

    ProcessDefinitionEntity definition = deploy("testCustomType.bpmn20.xml", "customTypeProcess");

    ActivityImpl activity = definition.findActivity("customTask");
    assertThat(activity.getActivityBehavior()).isSameAs(TestParseListener.BEHAVIOR);
  }

  @Test
  public void testRegisteredCustomTypeFluxnovaNamespaceIsCaseInsensitive() {
    buildEngine(true, "my-custom");

    ProcessDefinitionEntity definition = deploy("testCustomTypeFluxnovaNamespace.bpmn20.xml", "customTypeFluxnovaProcess");

    ActivityImpl activity = definition.findActivity("customTask");
    assertThat(activity.getActivityBehavior()).isSameAs(TestParseListener.BEHAVIOR);
  }

  @Test
  public void testRegisteredCustomTypeWithoutListenerFailsWithMissingBehavior() {
    buildEngine(false, "my-custom");

    // type is accepted, but nobody set a behavior
    Throwable thrown = catchThrowable(() -> deploy("testCustomType.bpmn20.xml", "customTypeProcess"));

    assertThat(thrown).isInstanceOf(ParseException.class);
    assertThat(thrown.getMessage())
        .contains("One of the attributes 'class', 'delegateExpression', 'type', or 'expression' is mandatory")
        .doesNotContain("Invalid usage of type attribute");
  }

  @Test
  public void testUnregisteredTypeFailsWithInvalidUsage() {
    buildEngine(true);

    assertThatThrownBy(() -> deploy("testCustomType.bpmn20.xml", "customTypeProcess"))
        .isInstanceOf(ParseException.class)
        .hasMessageContaining("Invalid usage of type attribute on serviceTask: 'my-custom'");
  }

  @Test
  public void testDifferentRegisteredTypeStillFailsForOtherType() {
    buildEngine(true, "something-else");

    assertThatThrownBy(() -> deploy("testCustomType.bpmn20.xml", "customTypeProcess"))
        .isInstanceOf(ParseException.class)
        .hasMessageContaining("Invalid usage of type attribute on serviceTask: 'my-custom'");
  }

  @Test
  public void testBuiltInTypesUnaffectedWithRegisteredCustomType() {
    buildEngine(true, "my-custom");
    assertBuiltInTypes();
  }

  @Test
  public void testBuiltInTypesUnaffectedWithoutRegisteredCustomTypes() {
    buildEngine(false);
    assertBuiltInTypes();
  }

  protected void assertBuiltInTypes() {
    ProcessDefinitionEntity definition = deploy("testBuiltInTypes.bpmn20.xml", "builtInTypesProcess");

    assertThat(definition.findActivity("mailTask").getActivityBehavior()).isInstanceOf(MailActivityBehavior.class);
    assertThat(definition.findActivity("shellTask").getActivityBehavior()).isInstanceOf(ShellActivityBehavior.class);
    assertThat(definition.findActivity("externalTask").getActivityBehavior()).isInstanceOf(ExternalTaskActivityBehavior.class);
  }

  @Test
  public void testSetterIsNullSafe() {
    ProcessEngineConfigurationImpl configuration = (ProcessEngineConfigurationImpl) ProcessEngineConfiguration
        .createStandaloneInMemProcessEngineConfiguration();

    assertThat(configuration.getCustomServiceTaskTypes()).isNotNull().isEmpty();
    configuration.setCustomServiceTaskTypes(null);
    assertThat(configuration.getCustomServiceTaskTypes()).isNotNull().isEmpty();
  }
}
