package com.grash.service;

import com.grash.dto.RequestApproveDTO;
import com.grash.mapper.WorkflowMapper;
import com.grash.model.Company;
import com.grash.model.Asset;
import com.grash.model.Location;
import com.grash.model.PurchaseOrderCategory;
import com.grash.model.Request;
import com.grash.model.User;
import com.grash.model.WorkOrder;
import com.grash.model.WorkOrderCategory;
import com.grash.model.Workflow;
import com.grash.model.WorkflowAction;
import com.grash.model.WorkflowCondition;
import com.grash.model.enums.workflow.RequestAction;
import com.grash.model.enums.Priority;
import com.grash.model.enums.workflow.RequestCondition;
import com.grash.model.enums.workflow.WorkOrderAction;
import com.grash.model.enums.workflow.WorkOrderCondition;
import com.grash.repository.AssetRepository;
import com.grash.repository.PurchaseOrderRepository;
import com.grash.repository.RequestRepository;
import com.grash.repository.UserRepository;
import com.grash.repository.WorkOrderRepository;
import com.grash.repository.WorkflowRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkflowServiceTest {

    @InjectMocks
    private WorkflowService workflowService;

    @Mock
    private WorkflowRepository workflowRepository;
    @Mock
    private WorkflowMapper workflowMapper;
    @Mock
    private WorkOrderRepository workOrderRepository;
    @Mock
    private RequestRepository requestRepository;
    @Mock
    private AssetRepository assetRepository;
    @Mock
    private PurchaseOrderRepository purchaseOrderRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private RequestService requestService;

    @BeforeEach
    void setUp() {
        workflowService.setRequestService(requestService);
    }

    private Location location(Long id, Location parent) {
        Location location = new Location();
        location.setId(id);
        location.setParentLocation(parent);
        return location;
    }

    private Workflow buildApproveWorkflow(Location conditionLocation, Company company) {
        WorkflowCondition condition = WorkflowCondition.builder()
                .requestCondition(RequestCondition.LOCATION_IS)
                .location(conditionLocation)
                .build();
        WorkflowAction action = WorkflowAction.builder()
                .requestAction(RequestAction.APPROVE)
                .build();
        Workflow workflow = new Workflow();
        workflow.setCompany(company);
        workflow.setSecondaryConditions(new ArrayList<>(List.of(condition)));
        workflow.setAction(action);
        workflow.setEnabled(true);
        return workflow;
    }

    @Test
    void runRequest_locationConditionOnParent_approvesRequestInChildLocation() {
        Location campus = location(1L, null);
        Location department = location(2L, campus);
        Location room = location(3L, department);
        Request request = new Request();
        request.setId(10L);
        request.setLocation(room);

        Company company = mock(Company.class);
        when(company.getId()).thenReturn(1L);
        User owner = new User();
        owner.setId(2L);
        when(userRepository.findCompanyOwner(1L)).thenReturn(Optional.of(owner));

        workflowService.runRequest(buildApproveWorkflow(campus, company), request);

        verify(requestService).approveFromWorkflow(eq(10L), any(RequestApproveDTO.class), eq(owner));
    }

    @Test
    void runRequest_locationConditionOnUnrelatedLocation_doesNotApprove() {
        Location campus = location(1L, null);
        Location unrelated = location(4L, null);
        Request request = new Request();
        request.setId(10L);
        request.setLocation(unrelated);

        Company company = mock(Company.class);

        workflowService.runRequest(buildApproveWorkflow(campus, company), request);

        verify(requestService, never()).approveFromWorkflow(any(), any(), any());
    }

    @Test
    void runRequest_specificRoomCondition_approvesRequestInThatRoom() {
        Location room = location(3L, null);
        Request request = new Request();
        request.setId(10L);
        request.setLocation(room);

        Company company = mock(Company.class);
        when(company.getId()).thenReturn(1L);
        User owner = new User();
        owner.setId(2L);
        when(userRepository.findCompanyOwner(1L)).thenReturn(Optional.of(owner));

        workflowService.runRequest(buildApproveWorkflow(room, company), request);

        verify(requestService).approveFromWorkflow(eq(10L), any(RequestApproveDTO.class), eq(owner));
    }

    private Workflow workflow(WorkflowCondition condition, WorkflowAction action) {
        Workflow workflow = new Workflow();
        workflow.setSecondaryConditions(new ArrayList<>(List.of(condition)));
        workflow.setAction(action);
        workflow.setEnabled(true);
        return workflow;
    }

    private WorkOrderCategory workOrderCategory(Long id) {
        WorkOrderCategory category = new WorkOrderCategory();
        category.setId(id);
        return category;
    }

    @Test
    void runRequest_categoryCondition_matchesRequestWithThatWorkOrderCategory() {
        WorkflowCondition condition = WorkflowCondition.builder()
                .requestCondition(RequestCondition.CATEGORY_IS)
                .workOrderCategory(workOrderCategory(5L))
                .build();
        WorkflowAction action = WorkflowAction.builder()
                .requestAction(RequestAction.ASSIGN_PRIORITY)
                .priority(Priority.HIGH)
                .build();
        Request request = new Request();
        request.setCategory(workOrderCategory(5L));

        workflowService.runRequest(workflow(condition, action), request);

        assertThat(request.getPriority()).isEqualTo(Priority.HIGH);
        verify(requestRepository).save(request);
    }

    @Test
    void runRequest_categoryConditionSavedWithoutWorkOrderCategory_doesNotThrowNorRun() {
        // Workflows created from the web before the fix stored a purchase order category for requests
        PurchaseOrderCategory purchaseOrderCategory = new PurchaseOrderCategory();
        purchaseOrderCategory.setId(7L);
        WorkflowCondition condition = WorkflowCondition.builder()
                .requestCondition(RequestCondition.CATEGORY_IS)
                .purchaseOrderCategory(purchaseOrderCategory)
                .build();
        WorkflowAction action = WorkflowAction.builder()
                .requestAction(RequestAction.ASSIGN_PRIORITY)
                .priority(Priority.HIGH)
                .build();
        Request request = new Request();
        request.setCategory(workOrderCategory(5L));

        assertThatCode(() -> workflowService.runRequest(workflow(condition, action), request))
                .doesNotThrowAnyException();

        assertThat(request.getPriority()).isNotEqualTo(Priority.HIGH);
        verify(requestRepository, never()).save(any());
    }

    @Test
    void runWorkOrder_conditionWhoseAssetWasDeleted_neverMatches() {
        // The asset was deleted: ON DELETE SET NULL leaves the condition with a null asset
        WorkflowCondition condition = WorkflowCondition.builder()
                .workOrderCondition(WorkOrderCondition.ASSET_IS)
                .build();
        WorkflowAction action = WorkflowAction.builder()
                .workOrderAction(WorkOrderAction.ASSIGN_PRIORITY)
                .priority(Priority.HIGH)
                .build();
        Asset otherAsset = new Asset();
        otherAsset.setId(3L);
        WorkOrder withAsset = new WorkOrder();
        withAsset.setAsset(otherAsset);
        WorkOrder withoutAsset = new WorkOrder();

        workflowService.runWorkOrder(workflow(condition, action), withAsset);
        workflowService.runWorkOrder(workflow(condition, action), withoutAsset);

        assertThat(withAsset.getPriority()).isNotEqualTo(Priority.HIGH);
        assertThat(withoutAsset.getPriority()).isNotEqualTo(Priority.HIGH);
        verify(workOrderRepository, never()).save(any());
    }

    @Test
    void runWorkOrder_assignUserActionWhoseUserWasDeleted_keepsPrimaryUser() {
        // Deleting the user of an ASSIGN_USER action sets workflow_action.user_id to null
        WorkflowCondition condition = WorkflowCondition.builder()
                .workOrderCondition(WorkOrderCondition.PRIORITY_IS)
                .priority(Priority.HIGH)
                .build();
        WorkflowAction action = WorkflowAction.builder()
                .workOrderAction(WorkOrderAction.ASSIGN_USER)
                .build();
        User assignee = new User();
        assignee.setId(9L);
        WorkOrder workOrder = new WorkOrder();
        workOrder.setPriority(Priority.HIGH);
        workOrder.setPrimaryUser(assignee);

        workflowService.runWorkOrder(workflow(condition, action), workOrder);

        assertThat(workOrder.getPrimaryUser()).isSameAs(assignee);
        verify(workOrderRepository, never()).save(any());
    }

    @Test
    void hasMissingReferences_flagsConditionsAndActionsWhoseEntityWasDeleted() {
        WorkflowAction assignPriority = WorkflowAction.builder()
                .workOrderAction(WorkOrderAction.ASSIGN_PRIORITY)
                .priority(Priority.HIGH)
                .build();
        WorkflowCondition priorityIs = WorkflowCondition.builder()
                .workOrderCondition(WorkOrderCondition.PRIORITY_IS)
                .priority(Priority.HIGH)
                .build();
        Asset asset = new Asset();
        asset.setId(3L);

        assertThat(workflow(priorityIs, assignPriority).hasMissingReferences()).isFalse();
        assertThat(workflow(WorkflowCondition.builder()
                .workOrderCondition(WorkOrderCondition.ASSET_IS).asset(asset).build(), assignPriority)
                .hasMissingReferences()).isFalse();
        assertThat(workflow(WorkflowCondition.builder()
                .workOrderCondition(WorkOrderCondition.ASSET_IS).build(), assignPriority)
                .hasMissingReferences()).isTrue();
        // request "Category is" saved with a purchase order category (web bug) never matches either
        assertThat(workflow(WorkflowCondition.builder()
                .requestCondition(RequestCondition.CATEGORY_IS)
                .purchaseOrderCategory(new PurchaseOrderCategory()).build(), assignPriority)
                .hasMissingReferences()).isTrue();
        assertThat(workflow(priorityIs, WorkflowAction.builder()
                .workOrderAction(WorkOrderAction.ASSIGN_USER).build())
                .hasMissingReferences()).isTrue();
        assertThat(workflow(priorityIs, WorkflowAction.builder()
                .workOrderAction(WorkOrderAction.ASSIGN_CATEGORY)
                .workOrderCategory(workOrderCategory(5L)).build())
                .hasMissingReferences()).isFalse();
    }
}
