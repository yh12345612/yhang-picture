package com.yhang.yhangddd.insfrastruture.repository;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yhang.yhangddd.domain.space.repository.SpaceRepository;
import com.yhang.yhangddd.insfrastruture.mapper.SpaceMapper;
import org.springframework.stereotype.Service;
import com.yhang.yhangddd.domain.space.entity.Space;
@Service
public class SpaceRepositoryImpl extends ServiceImpl<SpaceMapper, Space> implements SpaceRepository {

}
