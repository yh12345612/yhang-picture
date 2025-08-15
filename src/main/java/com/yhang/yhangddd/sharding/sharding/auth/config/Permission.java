package com.yhang.yhangddd.sharding.sharding.auth.config;

public class Permission {
    private String key;
    private String name;

    // 构造函数
    public Permission() {}

    public Permission(String key, String name) {
        this.key = key;
        this.name = name;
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


    @Override
    public String toString() {
        return "Permission{" +
                "key='" + key + '\'' +
                ", name='" + name + '\'' +
                '}';
    }
}