-- 科技简报，已有库可单独执行，重复执行保留历史
create table if not exists tech_brief (
  link varchar(700) character set ascii collate ascii_bin primary key,
  category varchar(16) not null,
  title varchar(512) not null,
  source varchar(64) not null,
  published_at datetime not null comment '北京时间',
  key idx_brief_time (published_at)
) engine=InnoDB default charset=utf8mb4;

insert into sys_menu (menu_name,parent_id,order_num,path,component,is_cache,menu_type,perms,icon,create_by,create_time)
select '科技简报',0,0,'brief','brief/index',1,'C','brief:daily:list','message','admin',sysdate()
where not exists (select 1 from sys_menu where parent_id=0 and path='brief');

insert into sys_role_menu (role_id,menu_id)
select r.role_id,m.menu_id from sys_role r join sys_menu m on m.perms='brief:daily:list'
where r.role_key='common' and not exists
(select 1 from sys_role_menu a where a.role_id=r.role_id and a.menu_id=m.menu_id);
