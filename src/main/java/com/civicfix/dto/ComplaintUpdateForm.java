package com.civicfix.dto;

import com.civicfix.entity.enums.ComplaintPriority;
import com.civicfix.entity.enums.ComplaintStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Form-backing DTO used by Administrators to assign a department,
 * update status/priority, and record a remark in the complaint history log.
 */
public class ComplaintUpdateForm {

    /** Nullable if complaint is not yet assigned to a department. */
    private Long departmentId;

    @NotNull(message = "Status is required.")
    private ComplaintStatus status;

    @NotNull(message = "Priority is required.")
    private ComplaintPriority priority;

    @Size(max = 1000, message = "Remark must not exceed 1000 characters.")
    private String remark;

    public Long getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(Long departmentId) {
        this.departmentId = departmentId;
    }

    public ComplaintStatus getStatus() {
        return status;
    }

    public void setStatus(ComplaintStatus status) {
        this.status = status;
    }

    public ComplaintPriority getPriority() {
        return priority;
    }

    public void setPriority(ComplaintPriority priority) {
        this.priority = priority;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }
}
