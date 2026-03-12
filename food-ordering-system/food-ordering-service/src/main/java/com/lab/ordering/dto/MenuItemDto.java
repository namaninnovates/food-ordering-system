package com.lab.ordering.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;


/**
 * MenuItemDto
 *
 * <p>Mirrors the JSON payload returned by the Restaurant Service.
 * Uses {@code @JsonIgnoreProperties(ignoreUnknown=true)} so the
 * ordering service is tolerant of new fields added to the restaurant API.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class MenuItemDto {
    private Long id;
    private String category;
    private String name;
    private String description;
    private double price;
    private String dietaryTag;

    public MenuItemDto() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }
    public String getDietaryTag() { return dietaryTag; }
    public void setDietaryTag(String dietaryTag) { this.dietaryTag = dietaryTag; }
}
