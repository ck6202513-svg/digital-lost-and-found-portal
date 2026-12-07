package com.campus.lostfound.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CategoryDto {

    @NotBlank(message = "Category name is required")
    @Size(min = 2, max = 80)
    private String name;

    @NotBlank(message = "Icon class is required")
    @Size(max = 60)
    private String iconClass = "bi-box-seam";

    @Size(max = 255)
    private String description;

    @Size(max = 30)
    private String colorAccent = "#06b6d4";

    private int displayOrder = 12;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getIconClass() { return iconClass; }
    public void setIconClass(String iconClass) { this.iconClass = iconClass; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getColorAccent() { return colorAccent; }
    public void setColorAccent(String colorAccent) { this.colorAccent = colorAccent; }

    public int getDisplayOrder() { return displayOrder; }
    public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }
}
