package com.yhang.yhangddd.insfrastruture.repository;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yhang.yhangddd.domain.user.entity.User;
import com.yhang.yhangddd.domain.user.repository.UserRepository;
import com.yhang.yhangddd.insfrastruture.mapper.UserMapper;
import org.springframework.stereotype.Service;

@Service
public class UserRepositoryImpl extends ServiceImpl<UserMapper,User> implements UserRepository {

}
