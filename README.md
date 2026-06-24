# CampusGo - 校园活动报名与智能验票平台

面向高校活动场景的活动发布、报名、二维码凭证与现场验票平台。

## 截图预留

截图建议放在 `docs/images/`，后续可按以下文件名补充真实页面截图：

- `home.png`
- `activity-list.png`
- `activity-detail.png`
- `registration-ticket.png`
- `manage-activities.png`
- `check-in.png`
- `dashboard.png`

## 核心功能

### 学生端

- 浏览公开活动列表与活动详情
- 注册、登录和查看当前账号
- 报名活动、取消报名
- 查看我的报名、报名详情和二维码凭证
- 查询个人签到状态

### 主办方端

- 创建活动草稿
- 编辑草稿或审核驳回的活动
- 提交活动审核
- 查看我的活动列表与管理详情
- 扫码签到、手动签到、签到记录查询
- 查看单场活动报名、签到和最近签到统计

### 管理员端

- 审核活动通过或驳回
- 管理全部活动
- 查看任意活动签到与统计数据
- 查看平台概览，包括用户、活动、报名、签到和活动状态分布

## 技术架构

- 前端：Vue 3、TypeScript、Vite、Vue Router、Pinia、Element Plus、Axios、Sass
- 后端：Java 17、Spring Boot 3.3、Spring Security、JWT、MyBatis-Plus、Maven
- 数据库：MySQL 8.x
- 部署：Docker、Docker Compose、Nginx

## 项目亮点

- JWT + RBAC 权限控制，区分学生、主办方和管理员
- MySQL 条件更新实现报名名额原子扣减
- 并发报名测试验证活动不超卖
- 随机 token 二维码凭证，不携带个人隐私信息
- 签到记录唯一约束防止重复签到
- 二维码扫码与手动签到兜底
- 基于真实数据的活动统计与平台概览

## 系统角色与业务流程

学生流程：

1. 注册或登录账号。
2. 浏览公开活动。
3. 在报名时间内提交报名。
4. 查看报名凭证二维码。
5. 到场后由主办方扫码或手动签到。
6. 查看个人签到状态。

主办方流程：

1. 创建活动草稿。
2. 编辑并提交审核。
3. 管理员审核通过后活动公开发布。
4. 活动现场进行扫码或手动签到。
5. 查看签到记录与活动统计。

管理员流程：

1. 登录管理员账号。
2. 查看待审核活动。
3. 审核通过或填写原因驳回。
4. 查看平台概览和活动统计。

## 本地启动

### 1. 初始化数据库

确保本机 MySQL 已启动，然后执行：

```powershell
mysql -u root -p < D:\CampusGo\sql\01_init.sql
mysql -u root -p campusgo < D:\CampusGo\sql\02_demo_data.sql
```

`02_demo_data.sql` 是可重复导入的演示数据脚本。

### 2. 启动后端

进入后端目录：

```powershell
cd D:\CampusGo\campusgo-server
```

配置本地环境变量，示例：

```powershell
$env:CAMPUSGO_DB_USERNAME = "root"
$env:CAMPUSGO_DB_PASSWORD = "your_password"
$env:JWT_SECRET = "replace-with-a-long-random-local-secret"
```

启动：

```powershell
.\mvnw.cmd spring-boot:run
```

后端默认地址：

```text
http://localhost:8080
```

### 3. 启动前端

进入前端目录：

```powershell
cd D:\CampusGo\campusgo-web
npm install
npm run dev
```

前端默认地址：

```text
http://localhost:5173
```

Vite 开发代理会把 `/api` 转发到 `http://localhost:8080`。

## Docker 一键启动

复制环境变量模板：

```powershell
copy .env.example .env
```

编辑 `.env`，至少填写：

```text
MYSQL_ROOT_PASSWORD=
MYSQL_PASSWORD=
JWT_SECRET=
```

`JWT_SECRET` 必须是足够长的随机字符串，不要提交到 Git。

构建并启动：

```powershell
docker compose build
docker compose up -d
```

访问地址：

```text
前端：http://localhost
后端健康检查：http://localhost/api/health
活动分类：http://localhost/api/categories
```

Docker Compose 包含三个服务：

- `mysql`：MySQL 8.4，首次创建数据卷时自动执行 `sql/01_init.sql` 和 `sql/02_demo_data.sql`
- `campusgo-server`：Spring Boot 后端，使用 `docker` profile 和环境变量连接 MySQL
- `campusgo-web`：Nginx 托管前端静态资源，并把 `/api` 反向代理到后端容器

停止容器时可手动执行：

```powershell
docker compose stop
```

如需删除容器或数据卷，请先确认是否需要保留本地数据。

## 演示账号

本地演示管理员账号：

```text
username: admin
password: 123456
```

该账号仅用于本地演示，部署或公开演示前必须修改默认密码。

## API 文档

- 接口清单：`docs/06-接口清单.md`
- 后端详细说明：`campusgo-server/README.md`
- 旧版接口设计记录：`docs/03-接口设计.md`

## 项目结构

```text
D:\CampusGo
├── campusgo-server      # Spring Boot 后端
├── campusgo-web         # Vue 3 前端
├── sql                  # 数据库初始化与演示数据
├── docs                 # 项目文档
├── docker-compose.yml   # Docker Compose 编排
├── .env.example         # Docker 环境变量模板
└── README.md            # 项目首页文档
```

## 测试与验证

后端测试：

```powershell
cd D:\CampusGo\campusgo-server
.\mvnw.cmd test
```

前端检查：

```powershell
cd D:\CampusGo\campusgo-web
npm run lint
npm run build
```

当前后端集成测试覆盖认证、活动审核、公开浏览、报名、并发名额扣减、二维码、扫码签到、手动签到、签到记录和统计接口。

## 后续规划

- 摄像头扫码
- 图片上传
- 报名名单导出
- 消息通知
- 用户与角色管理
- Redis 缓存与限流
