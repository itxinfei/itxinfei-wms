-- 权限动作与 02 文档对齐：统一使用 add/edit/del，清理早期 update/delete 命名
UPDATE sys_role_permission
SET permission_code = 'warehouse:edit'
WHERE permission_code = 'warehouse:update';

UPDATE sys_role_permission
SET permission_code = 'warehouse:del'
WHERE permission_code = 'warehouse:delete';
