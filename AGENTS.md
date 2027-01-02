# AI 研发团队

用户以“团队接单”提出需求时，由当前会话担任负责人。先用 `bin/team list` 检查是否已有对应任务，再用 `bin/team new '需求'` 登记新任务。继续工单时先读 `bin/team show 编号`。一次只推进一个工作区中的一项开发，保护用户未提交的修改。

在当前会话按 `bin/team prompt 编号` 逐阶段履职，核对实际产物后用 `bin/team pass 编号 '证据'` 记录，注明会话代办，不能声称独立评审。需要独立执行时由用户启动命令行模式，见 [团队手册](team/README.md)。遇到缺陷用 back 退回修复并重验，遇到缺失信息用 block 记录。交付时报告工单号、已验证结果、风险与当前阶段。没有明确授权和实际交付记录不得通过待发布阶段。

后端从根目录检查 Maven 模块，前端在 Jason-ui。优先跑受影响测试，按需执行 `mvn test` 和 `npm run build:prod`。不得把跳过测试、无测试或构建成功写成业务验收通过。工单只记录脱敏摘要。

## 项目概览

Jason 是基于 RuoYi-Vue 改造的后台管理系统，保留上游 MIT 许可和原作者署名，业务代码与界面品牌已迁到 `Jason` / `com.jason`。后端是 Java 17、Spring Boot 4、MyBatis、Spring Security、JWT、Redis、MySQL 的多 Maven 模块项目；前端是 Vue 3、Vite 5、Element Plus、Pinia 的单页应用。版本以根 `pom.xml` 和 `Jason-ui/package.json` 为准。

仓库当前没有后端 `src/test` 测试代码，`Jason-ui/package.json` 也没有 `test` 或 `lint` 脚本。`sh team/test.sh` 只模拟验证工单脚本，不覆盖应用功能。

## 仓库结构与职责

| 路径 | 职责 |
| --- | --- |
| `Jason-admin` | Spring Boot 启动入口、Web 控制器、运行配置与打包产物；`JasonApplication` 为入口，产物为 `target/Jason-admin.jar` |
| `Jason-framework` | Spring Security/JWT、请求过滤与拦截、AOP、Redis、动态数据源、全局异常处理和框架层服务 |
| `Jason-system` | 用户、角色、菜单、部门、字典、公告、日志等系统业务的领域模型、服务、Mapper 与 Mapper XML |
| `Jason-common` | 公共注解、`AjaxResult`/`TableDataInfo` 等基础模型、常量、异常、工具类、Excel/文件/XSS 支持 |
| `Jason-quartz` | Quartz 定时任务、执行日志、调度配置和任务工具 |
| `Jason-generator` | 表结构读取与代码生成；模板位于 `src/main/resources/vm` |
| `Jason-ui` | Vue 3 前端；API 在 `src/api`，页面在 `src/views`，路由、状态、组件、指令和工具在 `src` 下对应目录 |
| `sql` | 初始化脚本：先执行 `sql/ry_20260417.sql`，再执行 `sql/quartz.sql` |
| `team`、`bin/team`、`.team` | AI 研发团队工单工具与手册；`.team/tasks.sqlite` 是本机任务历史，默认不进 Git |

后端依赖方向为 `Jason-admin -> Jason-framework -> Jason-system -> Jason-common`，以及 `Jason-admin -> Jason-quartz/Jason-generator -> Jason-common`。公共能力放 `Jason-common`，框架配置放 `Jason-framework`，业务服务与数据访问放 `Jason-system`，HTTP 控制器放 `Jason-admin`。

## 后端约定

- 包根为 `com.jason`，配置前缀为 `jason.*`，Maven 构件使用 `Jason-*`。新代码不要重新引入 `ruoyi` 命名；现有源码注释、版权头、许可证及 README 中的上游署名应保留。
- 项目使用 Spring Boot 4 和 Jakarta API。Servlet 相关代码使用 `jakarta.servlet.*`，不要照搬旧版 `javax.servlet` 示例。依赖同时使用 `com.fasterxml.jackson.annotation.*` 注解与 `tools.jackson.*` 的 Jackson 3 类型，修改序列化器或调整依赖时先核对实际依赖，不要直接套用 Spring Boot 3 写法。
- 控制器通常继承 `BaseController`，返回 `AjaxResult` 或 `TableDataInfo`；分页列表调用 `startPage()` 和 `getDataTable(...)`。写操作加 `@Log(title = ..., businessType = ...)`，接口权限使用 `@PreAuthorize("@ss.hasPermi('模块:资源:动作')")`。除登录、注册、验证码等明确匿名接口外，接口默认需要 JWT 鉴权。
- 系统业务遵循 Controller -> `I*Service`/实现类 -> `*Mapper` 接口 -> Mapper XML 的分层。领域类位于 `com.jason.**.domain`，Mapper XML 放在各模块的 `src/main/resources/mapper/<模块>/*Mapper.xml`；MyBatis 扫描 `classpath*:mapper/**/*Mapper.xml`。
- 系统初始化表结构在 `sql/ry_20260417.sql`，Quartz 表在 `sql/quartz.sql`。修改表结构时同步维护初始化脚本；已有数据库不要重复执行初始化脚本。
- `application.yml` 配置服务端口、Redis、上传和日志等公共项，`application-druid.yml` 配置数据源。配置文件现有本地开发凭据和默认令牌密钥，禁止在回复、测试输出或工单中复述真实凭据，也不要把新增密钥提交到仓库；部署环境应使用配置覆盖或环境变量。

## 前端约定

- 前端位于 `Jason-ui`，`@` 指向 `src`。页面组件使用 `<script setup>`、Element Plus 和 Pinia；API 封装放在 `src/api/<模块>` 并通过 `@/utils/request` 发请求，复用其令牌注入、重复提交和错误处理，不要直接另建 Axios 实例。
- 菜单与动态路由由后端返回，页面权限沿用 `v-hasPermi` / `v-hasRole` 等现有机制。修改权限点时同步检查后端 `@PreAuthorize` 权限字符串与前端指令。
- `npm run dev` 启动 Vite，默认端口 80，并将 `/dev-api` 代理到 `http://localhost:8080`；环境 API 前缀由 `.env.development`、`.env.staging`、`.env.production` 中的 `VITE_APP_BASE_API` 决定。构建输出到 `Jason-ui/dist`，该目录已被忽略。
- README 使用 npm，但 Git 只跟踪 `Jason-ui/pnpm-lock.yaml`，`package-lock.json` 被 `Jason-ui/.gitignore` 忽略。不要提交 `package-lock.json`；变更依赖时同步维护已跟踪锁文件，或在团队明确切换包管理器后统一处理。

## 常用命令与验证

- 执行 Maven 前确认 `java -version` 和 `mvn -v` 使用的是 JDK 17；系统默认 Java 可能高于 17。后端验证优先使用 `mvn -pl <受影响模块> -am test`，跨模块或交付前使用 `mvn test`。构建使用 `mvn clean package`，启动使用 `java -jar Jason-admin/target/Jason-admin.jar`。注意 `bin/package.bat` 使用 `-Dmaven.test.skip=true`，不能作为已执行测试的证据。
- `Jason-admin` 默认监听 8080，运行依赖 MySQL 和 Redis。按 README 从仓库根目录启动时，上传目录为 `jason/uploadPath`，日志目录为 `jason/logs`；两者相对当前工作目录。
- 前端验证在 `Jason-ui` 执行 `npm run build:prod`，预发布构建使用 `npm run build:stage`。当前没有前端单测和 lint 脚本；功能验收仍需覆盖实际页面或接口行为。
- 新增或修改业务逻辑时优先补充对应测试；当前项目缺少测试基础设施不能作为省略业务验证的理由。最终说明中应区分“已运行的自动化检查”“已完成的业务验证”和“未验证项”。

## 文档排版偏好

除非用户另有指定，今后新建或排版所有支持富文本格式的文档时，主标题用三号黑体加粗，章节标题与正文均用四号楷体，各级标题加粗。全文用1.5倍行距，章节标题段前、段后各留0.5行。
