package com.civicfix.dto;

import com.civicfix.entity.enums.ComplaintStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Form-backing DTO used by Department Officers to update status and post remarks
 * on complaints assigned to their own department.
 */
public class OfficerUpdateForm {

    @NotNull(message = "Please select a status.")
    private ComplaintStatus status;

    @Size(max = 1000, message = "Remark must not exceed 1000 characters.")
    private String remark;

    public ComplaintStatus getStatus() {
        return status;
    }

    public void setStatus(ComplaintStatus status) {
        this.status = status;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }
}
