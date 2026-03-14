package com.example.myapplication.model.knowledge;

import java.util.List;

/**
 * 知识库实体（分类维度）
 */
public class KnowledgeBase {
    private String category;      // 分类标识（psychological/medical/daily）
    private String name;          // 知识库名称
    private String version;       // 版本号
    private List<KnowledgeItem> items; // 知识条目列表

    // Getter & Setter
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }

    public List<KnowledgeItem> getItems() { return items; }
    public void setItems(List<KnowledgeItem> items) { this.items = items; }
}
