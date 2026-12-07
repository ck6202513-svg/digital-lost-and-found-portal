package com.campus.lostfound.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public class ItemReportDto {

    @NotBlank(message = "Item name is required")
    @Size(min = 2, max = 150, message = "Item name must be between 2 and 150 characters")
    private String title;

    @NotNull(message = "Please select an item category")
    private Long categoryId;

    @NotBlank(message = "Detailed description is required")
    @Size(min = 10, max = 2000, message = "Description must be between 10 and 2000 characters")
    private String description;

    @NotNull(message = "Date is required")
    @PastOrPresent(message = "Date cannot be in the future")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate itemDate;

    @NotBlank(message = "Campus location is required")
    @Size(min = 2, max = 180, message = "Location must be between 2 and 180 characters")
    private String location;

    @Size(max = 1000, message = "Additional details cannot exceed 1000 characters")
    private String identifyingInfo;

    @Size(max = 180, message = "Contact info cannot exceed 180 characters")
    private String contactInfo;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public LocalDate getItemDate() { return itemDate; }
    public void setItemDate(LocalDate itemDate) { this.itemDate = itemDate; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getIdentifyingInfo() { return identifyingInfo; }
    public void setIdentifyingInfo(String identifyingInfo) { this.identifyingInfo = identifyingInfo; }

    public String getContactInfo() { return contactInfo; }
    public void setContactInfo(String contactInfo) { this.contactInfo = contactInfo; }
}
