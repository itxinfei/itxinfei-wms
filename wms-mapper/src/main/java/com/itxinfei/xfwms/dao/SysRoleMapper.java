package com.itxinfei.xfwms.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 角色只读查询：管理端建号/改角色需要可选角色清单。
 * 租户过滤由 MyBatis 租户插件处理。
 */
@Mapper
public interface SysRoleMapper {

    @Select("select code, name from sys_role where status = 1 and logic_del = 1 order by code")
    List<Map<String, Object>> selectEnabledRoles();
}
