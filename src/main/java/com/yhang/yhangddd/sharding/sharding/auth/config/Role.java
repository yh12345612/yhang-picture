package com.yhang.yhangddd.sharding.sharding.auth.config;

import java.util.List;

public class Role {
    private String key;
    private String name;
    private List<String> permissions; // 存储权限 key 的列表
    private String description;

    // 构造函数
    public Role() {}

    public Role(String key, String name, List<String> permissions, String description) {
        this.key = key;
        this.name = name;
        this.permissions = permissions;
        this.description = description;
    }

    // Getters and Setters
    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public List<String> getPermissions() {
        return permissions;
    }

    public void setPermissions(List<String> permissions) {
        this.permissions = permissions;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    @Override
    public String toString() {
        return "Role{" +
                "key='" + key + '\'' +
                ", name='" + name + '\'' +
                ", permissions=" + permissions +
                ", description='" + description + '\'' +
                '}';
    }
}