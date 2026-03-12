package com.lab.restaurant.model;



/**
 * Represents a single item on the restaurant's menu.
 */
public class MenuItem {
    private Long id;
    private String category;
    private String name;
    private String description;
    private double price;
    private String dietaryTag;

    public MenuItem() {}

    public MenuItem(Long id, String category, String name, String description, double price, String dietaryTag) {
        this.id = id;
        this.category = category;
        this.name = name;
        this.description = description;
        this.price = price;
        this.dietaryTag = dietaryTag;
    }

    public static MenuItemBuilder builder() {
        return new MenuItemBuilder();
    }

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

    public static class MenuItemBuilder {
        private Long id;
        private String category;
        private String name;
        private String description;
        private double price;
        private String dietaryTag;

        public MenuItemBuilder id(Long id) { this.id = id; return this; }
        public MenuItemBuilder category(String category) { this.category = category; return this; }
        public MenuItemBuilder name(String name) { this.name = name; return this; }
        public MenuItemBuilder description(String description) { this.description = description; return this; }
        public MenuItemBuilder price(double price) { this.price = price; return this; }
        public MenuItemBuilder dietaryTag(String dietaryTag) { this.dietaryTag = dietaryTag; return this; }

        public MenuItem build() {
            return new MenuItem(id, category, name, description, price, dietaryTag);
        }
    }
}
