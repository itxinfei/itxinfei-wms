package com.itxinfei.xfwms.ai;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.xfwms.dao.AiChannelMapper;
import com.itxinfei.xfwms.entity.AiChannelEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AiChannelService {

    private final AiChannelMapper mapper;

    public AiChannelService(AiChannelMapper mapper) {
        this.mapper = mapper;
    }

    public List<AiChannelEntity> listEnabled() {
        return mapper.selectList(Wrappers.<AiChannelEntity>lambdaQuery()
                .eq(AiChannelEntity::getEnabled, true)
                .orderByAsc(AiChannelEntity::getPriority)
                .orderByAsc(AiChannelEntity::getId));
    }

    public boolean hasEnabled() {
        return mapper.selectCount(Wrappers.<AiChannelEntity>lambdaQuery()
                .eq(AiChannelEntity::getEnabled, true)) > 0;
    }

    public Page<AiChannelEntity> page(Page<AiChannelEntity> page, String name) {
        return mapper.selectPage(page, Wrappers.<AiChannelEntity>lambdaQuery()
                .like(StringUtils.hasText(name), AiChannelEntity::getName, name)
                .orderByAsc(AiChannelEntity::getPriority)
                .orderByAsc(AiChannelEntity::getId));
    }

    public AiChannelEntity get(Long id) {
        return id == null ? null : mapper.selectById(id);
    }

    public void save(AiChannelEntity entity) {
        mapper.insert(entity);
    }

    public void update(AiChannelEntity entity) {
        mapper.updateById(entity);
    }

    public void remove(Long id) {
        mapper.deleteById(id);
    }

    /**
     * 回写最近一次健康状态。成功只在状态变化时写，失败每次都写，便于页面看到最近错误。
     */
    public void touch(Long id, String status, String error) {
        if (id == null) {
            return;
        }
        mapper.update(null, Wrappers.<AiChannelEntity>lambdaUpdate()
                .eq(AiChannelEntity::getId, id)
                .set(AiChannelEntity::getLastStatus, status)
                .set(AiChannelEntity::getLastError, error)
                .set(AiChannelEntity::getLastCheckedTime, LocalDateTime.now())
                .set(AiChannelEntity::getUpdateTime, LocalDateTime.now()));
    }
}
