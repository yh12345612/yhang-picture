package com.yhang.yhangddd.insfrastruture.repository;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yhang.yhangddd.domain.picture.entity.Picture;
import com.yhang.yhangddd.domain.picture.repository.PictureRepository;
import com.yhang.yhangddd.insfrastruture.mapper.PictureMapper;
import org.springframework.stereotype.Service;

@Service
public class PictureRepositoryImpl extends ServiceImpl<PictureMapper, Picture> implements PictureRepository {

}
