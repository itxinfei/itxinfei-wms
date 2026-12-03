package com.itxinfei.xfwms.factory;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.itxinfei.xfwms.common.constants.CodeConstant;
import com.itxinfei.xfwms.common.tenant.TenantContext;
import com.itxinfei.xfwms.common.utils.SpringUtils;
import com.itxinfei.xfwms.dao.*;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.support.atomic.RedisAtomicLong;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 单号生成器：前缀 + yyyyMMdd + 4 位日流水。
 * Redis 键按「租户 + 前缀 + 日期」隔离，首次使用从当前租户当天最后一个单号初始化；
 * 不在启动期扫库，避免无租户上下文时把应用启动带崩。
 */
@Component
@Slf4j
public class CodeFactory {

    private static final String KEY = "BILL-CODE-INCR";
    private static final DateTimeFormatter DATE = DateTimeFormatter.BASIC_ISO_DATE;
    private static final int SEQ_LENGTH = 4;

    private final RedisTemplate<Object, Object> redisTemplate;

    /** tenantId:prefix:date -> 自增器 */
    private final Map<String, RedisAtomicLong> atomicCache = new ConcurrentHashMap<>();

    private final Map<String, Class<? extends BaseMapper<?>>> mapperMap = Map.ofEntries(
            Map.entry(CodeConstant.WAREHOUSE, WarehouseMapper.class),
            Map.entry(CodeConstant.AREA, AreaMapper.class),
            Map.entry(CodeConstant.LOCATION, LocationMapper.class),
            Map.entry(CodeConstant.GOODSTYPE, GoodsTypeMapper.class),
            Map.entry(CodeConstant.GOODS, GoodsMapper.class),
            Map.entry(CodeConstant.CHECK, CheckMapper.class),
            Map.entry(CodeConstant.CHECKTASK, CheckTaskMapper.class),
            Map.entry(CodeConstant.INCREASEDECREASE, IncreaseDecreaseMapper.class),
            Map.entry(CodeConstant.RECEIPT, ReceiptMapper.class),
            Map.entry(CodeConstant.RECEIVING, ReceivingMapper.class),
            Map.entry(CodeConstant.GROUNDING, GroundingMapper.class),
            Map.entry(CodeConstant.OUTBOUND, OutboundMapper.class),
            Map.entry(CodeConstant.PICKING, PickingMapper.class),
            Map.entry(CodeConstant.HANDOVER, HandoverMapper.class),
            Map.entry(CodeConstant.OWNER, OwnerMapper.class)
    );

    public CodeFactory(RedisTemplate<Object, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public String nextCode(String name) {
        Long tenantId = TenantContext.require();
        String date = LocalDate.now().format(DATE);
        String cacheKey = tenantId + ":" + name + ":" + date;
        RedisAtomicLong atomic = atomicCache.computeIfAbsent(cacheKey, k -> initAtomic(tenantId, name, date));
        long codeNum = atomic.incrementAndGet();
        return name + date + String.format("%0" + SEQ_LENGTH + "d", codeNum);
    }

    private RedisAtomicLong initAtomic(Long tenantId, String name, String date) {
        String redisKey = KEY + "-" + tenantId + "-" + name + "-" + date;
        RedisAtomicLong atomic = new RedisAtomicLong(redisKey, redisTemplate.getConnectionFactory());
        if (atomic.get() == 0L) {
            atomic.set(readMaxCodeNum(name, name + date));
        }
        return atomic;
    }

    /** 读当前租户该表当天最后一个编码的流水号，没有则 0 */
    @SneakyThrows
    @SuppressWarnings({"unchecked", "rawtypes"})
    private long readMaxCodeNum(String name, String prefix) {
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
        if (code == null || !code.startsWith(prefix)) {
            return 0L;
        }
        String seq = code.substring(prefix.length());
        if (seq.length() > SEQ_LENGTH) {
            // 历史单号用的是时分秒后缀，取末 4 位保持新单号四位数格式
            seq = seq.substring(seq.length() - SEQ_LENGTH);
        }
        try {
            return Long.parseLong(seq);
        } catch (NumberFormatException e) {
            log.warn("单号解析失败: {}", code);
            return 0L;
        }
    }
}
