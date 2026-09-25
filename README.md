# 政务大厅自助填表机窗口分组备注归档系统

## 项目简介

本系统用于政务大厅自助填表机资产管理，支持办事窗口分组绑定、窗口归属调整、业务备注标签维护和按标签筛选设备。

新增**窗口停办应急接管**能力：窗口分组因装修、断电或临时管控整组停办时，可创建应急事件并一键把停办分组内在线自助填表机整体接管至备用分组；停办结束后按逐台快照回切，事件期间被人工调整的设备列为冲突保留，确认后方可完成事件。

## 应急接管功能说明

- 事件生命周期：`DRAFT 待启用 → ACTIVE 进行中 → ROLLED_BACK 已回切 → COMPLETED 已完成`，已完成事件不可再次启用或回切。
- 启用时为每台设备冻结逐台快照（接管前/目标分组ID与名称、设备在线状态），历史详情不依赖后来变化的分组名称。
- 在线设备一次性接管到备用分组；离线设备不迁移，列入“离线未接管”清单。
- 同一事件并发启用/回切通过事件行锁（`SELECT ... FOR UPDATE`）串行化；同一设备不能同时被两个进行中的事件接管（`t_emergency_event_device` 上的唯一占用约束 + 设备归属双重保护）。
- 备用分组已停用、与停办分组相同、事件范围内没有可接管在线设备、设备被其他事件占用时，启用整体拒绝，事务回滚，不产生部分迁移。
- 回切只恢复仍处于本事件备用分组且未被人工调整的设备（结果 `RESTORED`）；事件期间被人工改到其他分组的设备保留现状（结果 `CONFLICT_KEPT`），存在冲突时必须确认“保留人工调整”才能完成事件。
- 普通单台窗口变更记录为 `MANUAL`，应急接管/回切分别记录为 `EMERGENCY_TAKEOVER` / `EMERGENCY_ROLLBACK`，窗口变更台账可按类型筛选并跳转关联事件；人工变更不会覆盖事件快照。
- 相关表：`t_emergency_event`（事件主表）、`t_emergency_event_device`（逐台快照），设备表新增 `active_emergency_event_id` 占用标记；后端启动时对已有数据库幂等补表补列（`SchemaInitializer`）。

## 技术栈

- 前端：Vue 3、Vite、Element Plus
- 后端：Spring Boot 3.3、JDK 17、MyBatis Plus、Redis
- 数据库：MySQL 8.0
- 部署：Docker Compose

## 端口说明

| 服务 | 地址或端口 |
| --- | --- |
| 前端访问地址 | http://localhost:8235 |
| 后端 API 地址 | http://localhost:8335/api |
| MySQL | 127.0.0.1:3535 |
| Redis | 127.0.0.1:6635 |

端口统一维护在根目录 `.env`，示例配置见 `.env.example`。

## 启动方式

```bash
cd /Users/Admin/Desktop/solo-0601/xgs-0701/xgs-组1/xgs-25
docker compose up -d --build
```

## 单独编译验证

```bash
cd backend
mvn compile -q
```

```bash
cd frontend
npm ci
npm run build
```

## Docker 构建说明

Docker Compose 使用固定端口并绑定 `127.0.0.1`；后端容器内部端口保持 8130，外部访问端口由 `.env` 的 `BACKEND_PORT=8335` 提供。

## 常见问题

- 后端编译失败时先执行 `mvn -version` 检查 JDK，再检查 Lombok、Maven 编译插件和 `pom.xml` 是否被忽略。
- 前端构建失败时优先按实际报错检查 import 路径、导出名、Vite 代理端口和构建期语法。
- 页面中文乱码时检查源码、SQL 初始化脚本、数据库字符集、连接串编码和已有 Docker volume 数据；初始化 SQL 已增加 `SET NAMES utf8mb4;`。
