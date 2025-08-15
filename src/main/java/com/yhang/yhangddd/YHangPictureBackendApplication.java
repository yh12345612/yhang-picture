package com.yhang.yhangddd;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

@SpringBootApplication
@MapperScan("com.yhang.yhangddd.insfrastruture.mapper")
@EnableAspectJAutoProxy(exposeProxy = true)
public class YHangPictureBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(YHangPictureBackendApplication.class, args);
    }

}
