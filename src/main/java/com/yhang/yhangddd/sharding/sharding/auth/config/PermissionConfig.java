package com.yhang.yhangddd.sharding.sharding.auth.config;

import java.util.List;

public class PermissionConfig {
    private List<Permission> permissions;
    private List<Role> roles;

    // 构造函数
    public PermissionConfig() {}

    public PermissionConfig(List<Permission> permissions, List<Role> roles) {
        this.permissions = permissions;
        this.roles = roles;
    }

    // Getters and Setters
    public List<Permission> getPermissions() {
        return permissions;
    }

    public void setPermissions(List<Permission> permissions) {
        this.permissions = permissions;
    }

    public List<Role> getRoles() {
        return roles;
    }

    public void setRoles(List<Role> roles) {
        this.roles = roles;
    }

    @Override
    public String toString() {
        return "PermissionConfig{" +
                "permissions=" + permissions +
                ", roles=" + roles +
                '}';
    }
}