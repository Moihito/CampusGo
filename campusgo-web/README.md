# CampusGo Web

CampusGo Web 是 CampusGo 校园活动平台的 Vue 3 前端。当前已接入公开活动浏览、登录注册、学生报名、我的报名、二维码凭证、个人签到状态、主办方/管理员活动管理、审核、现场验票、活动统计和管理员平台概览。

## 技术栈

- Vue 3
- TypeScript
- Vite
- Vue Router 4
- Pinia
- Element Plus
- Axios
- Sass
- ESLint

## 安装依赖

```powershell
npm install
```

## 开发启动

先启动后端，再启动前端：

```powershell
npm run dev
```

默认前端地址：

```text
http://localhost:5173
```

Vite 开发代理：

```text
/api -> http://localhost:8080
```

## 构建与检查

```powershell
npm run lint
npm run build
```

## 环境变量

开发环境使用 `.env.development`：

```text
VITE_API_BASE_URL=/api
```

不要在前端项目中保存真实 token、密码、`JWT_SECRET` 或其他后端密钥。

## 演示数据

本地数据库为空时，可以先导入初始化 SQL，再导入演示活动：

```powershell
mysql -u root -p < D:\CampusGo\sql\01_init.sql
mysql -u root -p campusgo < D:\CampusGo\sql\02_demo_data.sql
```

`02_demo_data.sql` 可重复执行，不会删除已有数据。

## 已完成页面

- `/` 首页
- `/activities` 活动广场
- `/activities/:id` 活动详情与学生报名
- `/registrations/my` 我的报名
- `/registrations/:id` 报名详情、二维码凭证、签到状态
- `/manage/activities` 活动管理
- `/manage/activities/create` 创建活动草稿
- `/manage/activities/:id/edit` 编辑活动
- `/manage/activities/:id` 管理详情、提交审核、管理员审核
- `/manage/activities/:id/check-ins` 现场验票、手动签到、签到记录
- `/manage/activities/:id/statistics` 活动报名、签到和最近签到统计
- `/admin/dashboard` 管理员平台概览
- `/login` 登录
- `/register` 注册
- `/404` 404 页面

## 角色说明

- `STUDENT`：浏览活动、报名、查看报名凭证和个人签到状态。
- `ORGANIZER`：创建草稿、编辑自己的草稿或驳回活动、提交审核、查看自己的签到页和活动统计。
- `ADMIN`：查看管理活动、审核待审核活动、进入任意有权限的签到页、查看活动统计和平台概览。

所有 `/manage/**` 页面都需要登录且要求 `ORGANIZER` 或 `ADMIN`。学生手动访问会被路由守卫拦截并返回首页。

## 主办方流程

1. 进入“活动管理”。
2. 创建活动草稿。
3. 在草稿或审核驳回状态下编辑活动。
4. 提交审核。
5. 活动发布后进入现场验票页查看签到情况，或进入数据统计页查看报名与签到汇总。

## 管理员审核流程

1. 进入“活动管理”。
2. 打开待审核活动的管理详情。
3. 选择“审核通过”或“驳回”。
4. 驳回时必须填写审核意见。

## 数据统计

- 主办方和管理员可以从活动管理列表或管理详情进入 `/manage/activities/:id/statistics`。
- 活动统计展示报名人数、签到人数、剩余名额、报名率、签到率、报名状态分布、签到方式分布和最近 5 条签到记录。
- 管理员可以从顶部导航或用户菜单进入 `/admin/dashboard`，查看用户、活动、报名、签到总量，活动状态分布和近期活动。

## 现场验票流程

现场验票页当前支持扫码枪输入或手动粘贴二维码内容，不接入摄像头扫码。

- 扫码签到：将扫码枪焦点保持在输入框，扫码后回车提交。
- 手动签到：根据后端能力，当前使用“报名记录 ID”和可选备注进行签到。
- 签到记录：支持关键词、签到方式筛选和分页。
