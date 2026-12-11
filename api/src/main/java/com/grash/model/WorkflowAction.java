package com.grash.model;

import com.grash.model.abstracts.CompanyAudit;
import com.grash.model.enums.AssetStatus;
import com.grash.model.enums.Priority;
import com.grash.model.enums.workflow.*;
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

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Workflow action defining what happens when conditions are met")
public class WorkflowAction extends CompanyAudit {
    @Schema(description = "Work order action to perform")
    private WorkOrderAction workOrderAction;
    @Schema(description = "Request action to perform")
    private RequestAction requestAction;
    @Schema(description = "Purchase order action to perform")
    private PurchaseOrderAction purchaseOrderAction;
    @Schema(description = "Part action to perform")
    private PartAction partAction;
    @Schema(description = "Task action to perform")
    private TaskAction taskAction;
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
    private WorkOrderCategory workOrderCategory;
    @ManyToOne(fetch = FetchType.LAZY)
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private Checklist checklist;
    @ManyToOne(fetch = FetchType.LAZY)
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private Vendor vendor;
    @ManyToOne(fetch = FetchType.LAZY)
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private PurchaseOrderCategory purchaseOrderCategory;

    @Schema(description = "String value for the action")
    private String value;

    @Schema(description = "Asset status to set")
    private AssetStatus assetStatus;

    @Schema(description = "Numeric value for the action")
    private Integer numberValue;

    /**
     * Whether this action points to an entity that no longer exists (it was deleted and the FK was set to null).
     * Such an action is skipped when the workflow runs.
     */
    public boolean hasMissingReference() {
        String type;
        boolean purchaseOrderType = false;
        if (workOrderAction != null) type = workOrderAction.name();
        else if (requestAction != null) type = requestAction.name();
        else if (purchaseOrderAction != null) {
            type = purchaseOrderAction.name();
            purchaseOrderType = true;
        } else return false;
        switch (type) {
            case "ASSIGN_ASSET":
                return asset == null;
            case "ASSIGN_LOCATION":
                return location == null;
            case "ASSIGN_USER":
                return user == null;
            case "ASSIGN_TEAM":
                return team == null;
            case "ASSIGN_VENDOR":
                return vendor == null;
            case "ADD_CHECKLIST":
                return checklist == null;
            case "ASSIGN_CATEGORY":
                return purchaseOrderType ? purchaseOrderCategory == null : workOrderCategory == null;
            default:
                return false;
        }
    }
}
