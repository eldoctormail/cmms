package com.grash.integration;

import com.grash.model.*;
import com.grash.model.enums.Priority;
import com.grash.model.enums.workflow.WFMainCondition;
import com.grash.model.enums.workflow.WorkOrderAction;
import com.grash.model.enums.workflow.WorkOrderCondition;
import com.grash.repository.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Deleting an entity referenced by a workflow must keep the workflow and flag it:
 * - a condition must not be removed, otherwise the workflow is left without conditions and applies to every work order;
 * - an action must not be removed, otherwise the whole workflow is deleted without any warning.
 */
@TestPropertySource(properties = "license-key=")
@Transactional
class WorkflowDeletedReferenceIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private WorkflowRepository workflowRepository;
    @Autowired
    private TeamRepository teamRepository;
    @Autowired
    private WorkOrderCategoryRepository workOrderCategoryRepository;
    @Autowired
    private CompanyRepository companyRepository;
    @Autowired
    private CompanySettingsRepository companySettingsRepository;
    @Autowired
    private SubscriptionRepository subscriptionRepository;
    @Autowired
    private SubscriptionPlanRepository subscriptionPlanRepository;
    @Autowired
    private EntityManager em;

    private Company company;

    @BeforeEach
    void setUpCompany() {
        SubscriptionPlan plan = subscriptionPlanRepository.save(SubscriptionPlan.builder()
                .name("Workflow Condition Test Plan")
                .monthlyCostPerUser(10.0)
                .yearlyCostPerUser(100.0)
                .features(new HashSet<>())
                .build());
        Subscription subscription = subscriptionRepository.save(Subscription.builder()
                .usersCount(5)
                .subscriptionPlan(plan)
                .build());
        CompanySettings settings = companySettingsRepository.save(new CompanySettings());
        company = new Company("WorkflowConditionCompany", 10, subscription);
        company.setCompanySettings(settings);
        company = companyRepository.save(company);
        settings.setCompany(company);
        companySettingsRepository.save(settings);
    }

    private Workflow createWorkflow(WorkflowCondition condition) {
        WorkflowAction action = new WorkflowAction();
        action.setWorkOrderAction(WorkOrderAction.ASSIGN_PRIORITY);
        action.setPriority(Priority.HIGH);
        return createWorkflow(condition, action);
    }

    private Workflow createWorkflow(WorkflowCondition condition, WorkflowAction action) {
        condition.setCompany(company);
        action.setCompany(company);

        Workflow workflow = new Workflow();
        workflow.setTitle("If condition then priority HIGH");
        workflow.setMainCondition(WFMainCondition.WORK_ORDER_CREATED);
        workflow.setSecondaryConditions(new ArrayList<>(List.of(condition)));
        workflow.setAction(action);
        workflow.setCompany(company);
        workflow.setEnabled(true);
        return workflowRepository.saveAndFlush(workflow);
    }

    private boolean conditionsMetFor(Workflow workflow, WorkOrder workOrder) {
        return workflow.getSecondaryConditions().stream().allMatch(c -> c.isMetForWorkOrder(workOrder));
    }

    @Test
    void deletingTeamOfCondition_keepsConditionAndWorkflowNoLongerMatches() {
        Team team = new Team();
        team.setName("Mechanics");
        team.setCompany(company);
        team = teamRepository.saveAndFlush(team);
        Long workflowId = createWorkflow(WorkflowCondition.builder()
                .workOrderCondition(WorkOrderCondition.TEAM_IS)
                .team(team)
                .build()).getId();
        em.clear();

        teamRepository.deleteById(team.getId());
        em.flush();
        em.clear();

        Workflow reloaded = workflowRepository.findById(workflowId).orElseThrow();
        assertThat(reloaded.getSecondaryConditions()).hasSize(1);
        WorkflowCondition condition = reloaded.getSecondaryConditions().iterator().next();
        assertThat(condition.getWorkOrderCondition()).isEqualTo(WorkOrderCondition.TEAM_IS);
        assertThat(condition.getTeam()).isNull();
        assertThat(conditionsMetFor(reloaded, new WorkOrder())).isFalse();
        assertThat(reloaded.hasMissingReferences()).isTrue();
    }

    @Test
    void deletingCategoryOfCondition_keepsConditionAndWorkflowNoLongerMatches() {
        WorkOrderCategory category = new WorkOrderCategory();
        category.setName("Electrical");
        category.setCompanySettings(company.getCompanySettings());
        category = workOrderCategoryRepository.saveAndFlush(category);
        Long workflowId = createWorkflow(WorkflowCondition.builder()
                .workOrderCondition(WorkOrderCondition.CATEGORY_IS)
                .workOrderCategory(category)
                .build()).getId();
        em.clear();

        workOrderCategoryRepository.deleteById(category.getId());
        em.flush();
        em.clear();

        Workflow reloaded = workflowRepository.findById(workflowId).orElseThrow();
        assertThat(reloaded.getSecondaryConditions()).hasSize(1);
        assertThat(reloaded.getSecondaryConditions().iterator().next().getWorkOrderCategory()).isNull();
        assertThat(conditionsMetFor(reloaded, new WorkOrder())).isFalse();
        assertThat(reloaded.hasMissingReferences()).isTrue();
    }

    @Test
    void deletingTeamOfAction_keepsWorkflowAndFlagsIt() {
        Team team = new Team();
        team.setName("Electricians");
        team.setCompany(company);
        team = teamRepository.saveAndFlush(team);
        WorkflowAction action = new WorkflowAction();
        action.setWorkOrderAction(WorkOrderAction.ASSIGN_TEAM);
        action.setTeam(team);
        Workflow workflow = createWorkflow(WorkflowCondition.builder()
                .workOrderCondition(WorkOrderCondition.PRIORITY_IS)
                .priority(Priority.HIGH)
                .build(), action);
        Long workflowId = workflow.getId();
        assertThat(workflow.hasMissingReferences()).isFalse();
        em.clear();

        teamRepository.deleteById(team.getId());
        em.flush();
        em.clear();

        Workflow reloaded = workflowRepository.findById(workflowId).orElseThrow();
        assertThat(reloaded.getAction()).isNotNull();
        assertThat(reloaded.getAction().getWorkOrderAction()).isEqualTo(WorkOrderAction.ASSIGN_TEAM);
        assertThat(reloaded.getAction().getTeam()).isNull();
        assertThat(reloaded.getSecondaryConditions()).hasSize(1);
        assertThat(reloaded.hasMissingReferences()).isTrue();
    }
}
