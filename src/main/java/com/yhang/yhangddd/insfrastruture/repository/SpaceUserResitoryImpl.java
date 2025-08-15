package com.yhang.yhangddd.insfrastruture.repository;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yhang.yhangddd.domain.space.entity.SpaceUser;
import com.yhang.yhangddd.domain.space.repository.SpaceUserResitory;
import com.yhang.yhangddd.insfrastruture.mapper.SpaceUserMapper;
import org.springframework.stereotype.Service;

@Service
public class SpaceUserResitoryImpl extends ServiceImpl<SpaceUserMapper, SpaceUser> implements SpaceUserResitory {
}
