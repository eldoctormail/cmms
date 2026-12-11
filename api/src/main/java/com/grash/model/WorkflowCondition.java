package com.grash.model;

import com.grash.model.abstracts.CompanyAudit;
import com.grash.model.enums.ApprovalStatus;
import com.grash.model.enums.Priority;
import com.grash.model.enums.Status;
import com.grash.model.enums.workflow.*;
import com.grash.utils.Helper;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.FetchType;

import java.util.Date;
import java.util.Objects;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Workflow condition defining criteria for triggering actions")
public class WorkflowCondition extends CompanyAudit {
    @Schema(description = "Work order condition type")
    private WorkOrderCondition workOrderCondition;
    @Schema(description = "Request condition type")
    private RequestCondition requestCondition;
    @Schema(description = "Purchase order condition type")
    private PurchaseOrderCondition purchaseOrderCondition;
    @Schema(description = "Part condition type")
    private PartCondition partCondition;
    @Schema(description = "Task condition type")
    private TaskCondition taskCondition;
    private Priority priority;
    @ManyToOne(fetch = FetchType.LAZY)
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private Asset asset;
    @ManyToOne(fetch = FetchType.LAZY)
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private Location location;
    @ManyToOne(fetch = FetchType.LAZY)
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private User user;
    @ManyToOne(fetch = FetchType.LAZY)
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private Team team;
    @ManyToOne(fetch = FetchType.LAZY)
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private Vendor vendor;
    @ManyToOne(fetch = FetchType.LAZY)
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private Part part;
    @ManyToOne(fetch = FetchType.LAZY)
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private WorkOrderCategory workOrderCategory;
    @ManyToOne(fetch = FetchType.LAZY)
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private PurchaseOrderCategory purchaseOrderCategory;
    @Schema(description = "Work order status to match")
    private Status workOrderStatus;
    @Schema(description = "Purchase order status to match")
    private ApprovalStatus purchaseOrderStatus;
    @Schema(description = "Start hour for created time range")
    private Integer createdTimeStart;
    @Schema(description = "End hour for created time range")
    private Integer createdTimeEnd;
    @Schema(description = "Start date for date range condition")
    private Date startDate;
    @Schema(description = "End date for date range condition")
    private Date endDate;
    @Schema(description = "Label to match for task conditions")
    private String label;
    @Schema(description = "Value to match for task conditions")
    private String value;
    @Schema(description = "Numeric value for comparison conditions")
    private Integer numberValue;

    // When the entity referenced by a condition is deleted, the FK is set to null. Such a condition must never
    // match: otherwise it would be dropped and the workflow would apply to every work order / request.
    public boolean isMetForWorkOrder(WorkOrder workOrder) {
        switch (Objects.requireNonNull(workOrderCondition)) {
            case TEAM_IS:
                return this.team != null && workOrder.getTeam() != null && workOrder.getTeam().getId().equals(this.team.getId());
            case PRIORITY_IS:
                return workOrder.getPriority() != null && workOrder.getPriority().equals(this.getPriority());
            case ASSET_IS:
                return this.asset != null && workOrder.getAsset() != null && workOrder.getAsset().getId().equals(this.asset.getId());
            case CATEGORY_IS:
                return this.workOrderCategory != null && workOrder.getCategory() != null && workOrder.getCategory().getId().equals(this.workOrderCategory.getId());
            case LOCATION_IS:
                return workOrder.getLocation() != null && this.location != null && workOrder.getLocation().isSameOrDescendantOf(this.location);
            case USER_IS:
                return this.user != null && workOrder.getPrimaryUser() != null && workOrder.getPrimaryUser().getId().equals(this.user.getId());
            case CREATED_AT_BETWEEN:
                return this.getCreatedTimeStart() != null && this.getCreatedTimeEnd() != null && workOrder.getCreatedAt().getHours() > this.getCreatedTimeStart() && workOrder.getCreatedAt().getHours() < (this.getCreatedTimeEnd());
            case DUE_DATE_BETWEEN:
                return workOrder.getDueDate() != null && workOrder.getDueDate().after(this.startDate) && workOrder.getDueDate().before(this.endDate);
            case STATUS_IS:
                return workOrder.getStatus().equals(this.workOrderStatus);
            case DUE_DATE_AFTER:
                return workOrder.getDueDate() != null && workOrder.getDueDate().after(this.endDate);
            default:
                return false;
        }
    }

    public boolean isMetForRequest(Request request) {
        switch (Objects.requireNonNull(requestCondition)) {
            case TEAM_IS:
                return this.team != null && request.getTeam() != null && request.getTeam().getId().equals(this.team.getId());
            case PRIORITY_IS:
                return request.getPriority() != null && request.getPriority().equals(this.getPriority());
            case ASSET_IS:
                return this.asset != null && request.getAsset() != null && request.getAsset().getId().equals(this.asset.getId());
            case CATEGORY_IS:
                return this.workOrderCategory != null && request.getCategory() != null && request.getCategory().getId().equals(this.workOrderCategory.getId());
            case LOCATION_IS:
                return request.getLocation() != null && this.location != null && request.getLocation().isSameOrDescendantOf(this.location);
            case USER_IS:
                return this.user != null && request.getPrimaryUser() != null && request.getPrimaryUser().getId().equals(this.user.getId());
            case CREATED_AT_BETWEEN:
                return request.getCreatedAt().getHours() > this.getCreatedTimeStart() && request.getCreatedAt().getHours() < (this.getCreatedTimeEnd());
            case DUE_DATE_BETWEEN:
                return request.getDueDate() != null && request.getDueDate().after(this.startDate) && request.getDueDate().before(this.endDate);
            case DUE_DATE_AFTER:
                return request.getDueDate() != null && request.getDueDate().after(this.endDate);
            default:
                return false;
        }
    }

    public boolean isMetForPurchaseOrder(PurchaseOrder purchaseOrder) {
        switch (Objects.requireNonNull(purchaseOrderCondition)) {
            case VENDOR_IS:
                return this.vendor != null && purchaseOrder.getVendor() != null && purchaseOrder.getVendor().getId().equals(this.vendor.getId());
            case STATUS_IS:
                return purchaseOrder.getStatus().equals(this.purchaseOrderStatus);
            case CATEGORY_IS:
                return this.purchaseOrderCategory != null && purchaseOrder.getCategory() != null && purchaseOrder.getCategory().getId().equals(this.purchaseOrderCategory.getId());
            case DUE_DATE_AFTER:
                return purchaseOrder.getShippingDueDate() != null && purchaseOrder.getShippingDueDate().after(this.endDate);
            case DUE_DATE_BETWEEN:
                return purchaseOrder.getShippingDueDate() != null && purchaseOrder.getShippingDueDate().after(this.startDate) && purchaseOrder.getShippingDueDate().before(this.endDate);
            default:
                return false;
        }
    }

    public boolean isMetForPart(Part part) {
        switch (Objects.requireNonNull(partCondition)) {
            case PART_IS:
                return this.part != null && part.getId().equals(this.part.getId());
            case QUANTITY_INFERIOR:
                return part.getQuantity() < this.numberValue;
            default:
                return false;
        }
    }


    public boolean isMetForTask(Task task) {
        switch (Objects.requireNonNull(taskCondition)) {
            case NAME_IS:
                return task.getTaskBase().getLabel().equals(this.label);
            case VALUE_IS:
                return task.getValue() != null && task.getValue().equals(this.value);
            case NAME_CONTAINS:
                return task.getTaskBase().getLabel().contains(this.label);
            case VALUE_CONTAINS:
                return task.getValue() != null && task.getValue().contains(this.value);
            case NUMBER_VALUE_INFERIOR:
                return task.getValue() != null && Helper.isNumeric(task.getValue()) && Double.parseDouble(task.getValue()) < this.getNumberValue();
            case NUMBER_VALUE_SUPERIOR:
                return task.getValue() != null && Helper.isNumeric(task.getValue()) && Double.parseDouble(task.getValue()) > this.getNumberValue();
            default:
                return false;
        }
    }

    /**
     * Whether this condition points to an entity that no longer exists (it was deleted and the FK was set to null).
     * Such a condition never matches, so the workflow never runs until the condition is edited.
     */
    public boolean hasMissingReference() {
        String type;
        boolean purchaseOrderType = false;
        if (workOrderCondition != null) type = workOrderCondition.name();
        else if (requestCondition != null) type = requestCondition.name();
        else if (purchaseOrderCondition != null) {
            type = purchaseOrderCondition.name();
            purchaseOrderType = true;
        } else if (partCondition != null) type = partCondition.name();
        else return false;
        switch (type) {
            case "ASSET_IS":
                return asset == null;
            case "LOCATION_IS":
                return location == null;
            case "USER_IS":
                return user == null;
            case "TEAM_IS":
                return team == null;
            case "VENDOR_IS":
                return vendor == null;
            case "PART_IS":
                return part == null;
            case "CATEGORY_IS":
                return purchaseOrderType ? purchaseOrderCategory == null : workOrderCategory == null;
            default:
                return false;
        }
    }
}
