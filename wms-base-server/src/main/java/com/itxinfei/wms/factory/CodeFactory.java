package com.itxinfei.wms.factory;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.itxinfei.wms.common.constants.CodeConstant;
import com.itxinfei.wms.common.tenant.TenantContext;
import com.itxinfei.wms.common.utils.SpringUtils;
import com.itxinfei.wms.dao.WarehouseMapper;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.support.atomic.RedisAtomicLong;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

/**
 * 单号生成器。按租户隔离 Redis 自增键，首次使用时从库里最后一个单号初始化，
 * 不在启动期扫库，避免无租户上下文时把应用启动带崩。
 */
@Component
@Slf4j
public class CodeFactory {

    private static final String KEY = "BILL-CODE-INCR";

    private final RedisTemplate<Object, Object> redisTemplate;

    /** tenantId:name -> 自增器 */
    private final Map<String, RedisAtomicLong> atomicCache = new HashMap<>();

    private final Map<String, Class<? extends BaseMapper<?>>> mapperMap = Map.of(
            CodeConstant.WAREHOUSE, WarehouseMapper.class
    );

    private final Map<String, Integer> codeLength = Map.ofEntries(
            Map.entry(CodeConstant.WAREHOUSE, 6),
            Map.entry(CodeConstant.AREA, 6),
            Map.entry(CodeConstant.LOCATION, 6),
            Map.entry(CodeConstant.GOODSTYPE, 6),
            Map.entry(CodeConstant.GOODS, 6),
            Map.entry(CodeConstant.CHECK, 6),
            Map.entry(CodeConstant.CHECKTASK, 6),
            Map.entry(CodeConstant.INCREASEDECREASE, 6),
            Map.entry(CodeConstant.RECEIPT, 6),
            Map.entry(CodeConstant.RECEIVING, 6),
            Map.entry(CodeConstant.GROUNDING, 6),
            Map.entry(CodeConstant.OUTBOUND, 6),
            Map.entry(CodeConstant.PICKING, 6),
            Map.entry(CodeConstant.HANDOVER, 6),
            Map.entry(CodeConstant.OWNER, 6)
    );

    public CodeFactory(RedisTemplate<Object, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public String nextCode(String name) {
        Long tenantId = TenantContext.require();
        String cacheKey = tenantId + ":" + name;
        RedisAtomicLong atomic = atomicCache.computeIfAbsent(cacheKey, k -> initAtomic(tenantId, name));
        long codeNum = atomic.incrementAndGet();
        String format = "%0" + codeLength.getOrDefault(name, 6) + "d";
        return name + String.format(format, codeNum);
    }

    private RedisAtomicLong initAtomic(Long tenantId, String name) {
        String redisKey = KEY + "-" + tenantId + "-" + name;
        RedisAtomicLong atomic = new RedisAtomicLong(redisKey, redisTemplate.getConnectionFactory());
        if (atomic.get() == 0L) {
            atomic.set(readMaxCodeNum(name));
        }
        return atomic;
    }

    /** 读当前租户该表的最后一个编码数字部分，没有则 0 */
    @SneakyThrows
    @SuppressWarnings({"unchecked", "rawtypes"})
    private long readMaxCodeNum(String name) {
        Class<? extends BaseMapper<?>> mapperClass = mapperMap.get(name);
        if (mapperClass == null) {
            return 0L;
        }
        BaseMapper mapper = SpringUtils.getBean(mapperClass);
        QueryWrapper<Object> wrapper = new QueryWrapper<>();
        wrapper.orderByDesc("create_time").last(" limit 1");
        Object entity = mapper.selectOne(wrapper);
        if (entity == null) {
            return 0L;
        }
        Method codeMethod = entity.getClass().getMethod("getCode");
        String code = (String) codeMethod.invoke(entity);
        if (code == null || code.isBlank()) {
            return 0L;
        }
        String[] part = code.split("(?<=\\D)(?=\\d)");
        try {
            return part.length > 1 ? Long.parseLong(part[1]) : 0L;
        } catch (NumberFormatException e) {
            log.warn("单号解析失败: {}", code);
            return 0L;
        }
    }
}
