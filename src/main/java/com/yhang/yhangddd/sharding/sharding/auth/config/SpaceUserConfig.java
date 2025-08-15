package com.yhang.yhangddd.sharding.sharding.auth.config;

import cn.hutool.core.io.resource.ResourceUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
@Component
public class SpaceUserConfig {
    public static PermissionConfig spaceUserConfig;
    static{
        String json = ResourceUtil.readUtf8Str("biz/spaceUserAuthConfig");
        spaceUserConfig= JSONUtil.toBean(json,PermissionConfig.class);
    }
    public List<String> getPermissionsByRole(String role)
    {
        if(StrUtil.isBlank(role))
        {
            return new ArrayList<>();
        }
        Role role1 = spaceUserConfig.getRoles().stream().filter(r -> role.equals(r.getKey())).findFirst().orElse(null);
        if(role1==null)return new ArrayList<>();
        return role1.getPermissions();
    }
}
