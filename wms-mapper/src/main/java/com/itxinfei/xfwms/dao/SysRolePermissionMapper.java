package com.itxinfei.xfwms.dao;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 角色权限（M1 简化：role_code -> permission_code，tenant 由插件过滤）
 */
@Mapper
public interface SysRolePermissionMapper {

    @Select("select permission_code from sys_role_permission where role_code = #{roleCode} and logic_del = 1")
    List<String> selectPermissions(@Param("roleCode") String roleCode);

    @Insert("insert into sys_role_permission(id, tenant_id, role_code, permission_code, logic_del) "
            + "values(#{id}, #{tenantId}, #{roleCode}, #{permissionCode}, 1)")
    int insertPermission(@Param("id") Long id,
                         @Param("tenantId") Long tenantId,
                         @Param("roleCode") String roleCode,
                         @Param("permissionCode") String permissionCode);
}
