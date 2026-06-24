# CampusGo SQL

## 初始化数据库

```powershell
mysql -u root -p < D:\CampusGo\sql\01_init.sql
```

## 导入演示数据

`02_demo_data.sql` 会新增可重复导入的公开演示活动，不会删除已有用户、角色、分类或业务数据，也不会修改 `admin` 账号和密码。

```powershell
mysql -u root -p campusgo < D:\CampusGo\sql\02_demo_data.sql
```

导入后可通过以下接口验证：

```powershell
curl "http://localhost:8080/api/activities?pageNum=1&pageSize=10"
```

脚本至少包含 5 个已发布活动，覆盖学术讲座、文体活动、志愿服务、创新创业、比赛竞赛等类型。
