package com.civicfix.dto;

import com.civicfix.entity.enums.ComplaintCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.web.multipart.MultipartFile;

/**
 * Form-backing DTO for submitting a new civic complaint.
 */
public class ComplaintCreateForm {

    @NotBlank(message = "Complaint title is required.")
    @Size(min = 5, max = 150, message = "Title must be between 5 and 150 characters.")
    private String title;

    @NotNull(message = "Please select a complaint category.")
    private ComplaintCategory category;

    @NotBlank(message = "Location or landmark is required.")
    @Size(min = 3, max = 255, message = "Location must be between 3 and 255 characters.")
    private String location;

    @NotBlank(message = "Please describe the issue.")
    @Size(min = 10, max = 2000, message = "Description must be between 10 and 2000 characters.")
    private String description;

    /** Optional evidence photo (max 5 MB, JPG/PNG/WEBP). */
    private MultipartFile photo;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public ComplaintCategory getCategory() {
        return category;
    }

    public void setCategory(ComplaintCategory category) {
        this.category = category;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public MultipartFile getPhoto() {
        return photo;
    }

    public void setPhoto(MultipartFile photo) {
        this.photo = photo;
    }
}
