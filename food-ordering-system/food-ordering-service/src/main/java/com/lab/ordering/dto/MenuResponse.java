package com.lab.ordering.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;


import java.util.List;

/**
 * Top-level response envelope from the Restaurant Service.
 *
 * <p>Example JSON:
 * <pre>
 * {
 *   "status":    "OK",
 *   "timestamp": "2024-01-15T12:00:00Z",
 *   "itemCount": 12,
 *   "items":     [ ... ]
 * }
 * </pre>
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class MenuResponse {
    private String status;
    private String timestamp;
    private int itemCount;
    private List<MenuItemDto> items;

    public MenuResponse() {}

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getTimestamp() { return timestamp; }
    public void setTimestamp(String timestamp) { this.timestamp = timestamp; }
    public int getItemCount() { return itemCount; }
    public void setItemCount(int itemCount) { this.itemCount = itemCount; }
    public List<MenuItemDto> getItems() { return items; }
    public void setItems(List<MenuItemDto> items) { this.items = items; }
}
