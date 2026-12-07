# 项目特有规范

以下为 ctool4j 项目**特有**规范（远端统一规范 `https://agent.c332030.com/AGENTS_COMMON.adoc` 未包含或仅通用化提及的部分）。与远端规范冲突时，以本项目特有规范为准。

## 命名前缀

- 命名前缀（适用范围：本仓库**新增、重构的主代码**类型；测试夹具、注解处理器测试样例、生成代码及既有存量不受约束，随变更迁移、不强制批量改名）：
  - 类（class）统一使用 `C` 固定前缀。
  - 接口（interface）按类型区分前缀：
    - **纯字段接口**（仅为数据对象提供属性/字段契约的接口，如 `ICId`、`ICName`、`ICCreateBy`）统一使用 `IC` 固定前缀。
    - **纯字段接口（`IC` 开头的接口）不声明 set 方法**（除非确有必要）：接口只暴露读取契约，写入能力由实现类承担（lombok `@Data`/`@Setter`、构造器、Builder）。原因是 `void setXxx(...)` 与 lombok 链式访问器不兼容：`@Accessors(chain = true)` 生成的 setter 返回 `this`，而返回值类型无法重写 `void` 方法，实现类无法同时满足「链式访问器」与「接口契约」——即"接口里一个 void setter 会挡掉所有想用链式 setter 的实现"，实现类编译失败。确有必要时（如需框架按接口写入）必须同时确认实现类不使用链式访问器，并在接口 javadoc 写明该约束。
    - **功能型接口**（定义行为/能力方法、作为组件或框架扩展点被实现，含 function 接口）**不要求** `IC` 前缀（非禁止，而是不强制）：新增的使用 `C` 前缀（如 `CFunction`、`CBiConsumer`、`CService`）；沿用 JDK/Hutool 等既有命名的函数式接口保持原名（如 `StringFunction`、`ToStringFunction`、`StartEndTimeConsumer`）。
  - **禁止新增裸 `I` 前缀**类型：不得仅以 `I` 开头（如 `ISecuritySession` 应为 `ICSecuritySession`、`IFoo` 应为 `ICFoo`）；既有裸 `I` 类型（如 `IGenericType`）随变更迁移。
  - **接口继承方向**：接口只可继承接口（`IC` → `IC`）；实现类继承实现类或实现接口（`C` → `C`/`IC`），**禁止出现 `C 继承 IC 继承 C`** 这种交叉。多栈（javax/jakarta）场景下"基层契约用正名、适配层加 `Spring` 限定"的具体取值见下文「javax/jakarta 双栈（抽象层 + 容器适配）」。

## javax/jakarta 双栈（抽象层 + 容器适配）

背景：`javax.servlet` 与 `jakarta.servlet` 的类型出现在 Spring 扩展点的方法签名里，业务模块无法只靠类型替换同时支持两套容器。项目按「抽象层（容器无关）+ 容器适配（容器相关）」落地，规则如下。

### 模块分层

- **base 模块（抽象契约，容器无关）**：`ctool4j-http-base`、`ctool4j-spring-base`、`ctool4j-spring-security-base`。只放不依赖任何 Servlet 包的接口、常量与工具。
- **容器适配层（`ctool4j-http-base` / `ctool4j-spring-base` / `ctool4j-spring-security-base` 内的容器落地部分）**：性质是**底层桥接**（类比 JDK 的 `sun.*`），只做「容器对象 ↔ 抽象层对象」的类型转换，不放业务逻辑。容器相关类**不拆独立模块、也不放公共源目录**，而是落在 base 模块内的两个档位目录：`src/main/java-jdk8` 放 javax 侧、`src/main/java-latest` 放 jakarta（最新 LTS）侧，两目录同包同名成对镜像，由根脚本按 `JDK_VERSION` 追加其一（追加语义天然互斥）——切换容器既不换依赖坐标、也不改 import，`JDK_VERSION` 一条即切。
- **公共内容的落点判定**：只与 Servlet 公共面有关（请求、响应、过滤器、转发器、跨包异常）→ `ctool4j-http-base`；属 Spring 扩展点体系（拦截器、响应体增强、请求工具、cors 配置与工具、错误响应组装）→ `ctool4j-spring-base`（**不引 servlet-api**，只用 `ctool4j-http-base` 的抽象类型）；安全侧（未认证、访问拒绝）→ `ctool4j-spring-security-base`；跨模块通用常量与返回体 → `ctool4j-definition`。
- **命名分层**（本仓库固定的继承方向）：
  - 基层契约用正名 `ICXxx`，如 `ICHandlerInterceptor`、`ICResponseBodyAdvice`。
  - 容器适配层与基层契约**同包**时必须另取名字避免重名，此时统一加 `Spring` 限定：`ICSpringHandlerInterceptor`、`ICSpringResponseBodyAdvice`（仍是**接口**，桥接方法用 `default` 一次给全）。不构成重名的适配层同名类（如 `ICFilter`、`CRequestUtils`、`CAuthenticationEntryPoint`、`CErrorController`）**沿用原名**，靠档位选源目录生效，不为加限定而改名——同名与否由「是否存在同包同名的基层契约」决定，不由"是否在适配层"决定。
  - 业务实现用 `C` 前缀，如 `CCorsInterceptor`。
  - **禁止 `C 继承 IC 继承 C`**：`IC` 只可继承 `IC`，`C` 只可继承 `C` 或实现 `IC`。

### 使用约束

- 子模块**不要直接使用适配模块的类**：优先用 base 的接口与类型；对外方法签名、接口参数也暴露 base 类型。
- 业务模块里把容器对象转成抽象层对象是**允许且必要**的边界用法（如 `CHttpServletResponse.of(response)`），但出现位置越少越好；base 已提供的能力不要再走适配层（例：取客户端 IP 用 `CHttpRequest#getClientIp`，不要解包适配器）。
- **不需要**为了实现两侧兼容而把业务类搬到适配模块：类留在原模块、把签名改成抽象层类型即可；只有签名被框架锁死（Spring 扩展点、`@RequestMapping` 参数）时，才落适配层同名接口/基类。
- 无容器依赖的类、常量、注解一律放 base（例：`CConfigurationProperties`、`CResourceUrlConstants`、cors 配置与工具）。
- 适配层同名类**只留必须接触容器的部分**（包装容器对象、被框架锁死的签名、两侧取值不同的常量）；不接触容器的算法与分支抽到 base 的公共类
  （按职责命名，如 `CHttpRequestUtils`、`CErrorUtils`、`CResourceUrlUtils`），适配层同名类**按需调用**它，公共实现只存一份、两侧不复制。
- base 公共类**按职责语义命名**：它们位于 base 层、多是 `@UtilityClass` 纯静态工具，若冠以 `CBaseXxx` 会被读成"抽象基类"（名副其实的错位）。
  例：`CHttpRequestUtils` 整族方法第一参即 `CHttpRequest`，比 `CBaseRequestUtils` 自解释。
- **例外：本身就是抽象基类时，`CBaseXxx` 正是正确命名**（如 `CBaseTypeHandler`——它确实被继承、承载模板方法与被继承的端点接线）。
  判据不是"名字里有没有 `Base`"，而是**"它到底是不是基类"**。
- base 公共类**不得与适配层同名类重名**：base 与适配模块同时在同一 classpath 上，同名同包的两份 class 会让 JVM 取先命中者且**不报错**，属不可控行为。
  故适配层已占用的主名（如 `CRequestUtils`）不能被 base 层再占用——这也意味着"把 base 实现改叫主名"的方案不可取。
- 适配层同名类的**标准形态**（既有做法：`CRequestUtils` ↔ `CHttpRequestUtils`）：base 公共类收「以抽象层对象为入参」的纯逻辑；适配层同名类保留**同名对外方法**，方法体只做「取当前容器对象 → 包装 → 委托 base」两件事。这样公共实现单份、两侧不复制，调用方换档位也零改动。
- **测试夹具可直接使用适配器**（如 `CHttpServletRequest.of(mockRequest)`）：测试要构造容器场景，属允许的转换边界；「少用适配层」的约束针对业务主代码。
- **严禁工具类继承工具类**：工具类（`@UtilityClass` 或纯静态工具）之间只用**调用（组合）**复用，不建立继承关系（工具类保持 final，不因复用而开继承口）。
- **编排也算逻辑**：多步调用序与放行判定（如「先设置跨域头 → 再判 OPTIONS 预检 → 返回是否继续」）下沉 base 只写一份（`CCorsUtils.handleAndContinue`）；适配层同名类只剩「包装容器对象 + 按 base 的返回值放行」。
- **容器逃生口唯一**：抽象层表达不了的能力（二进制输出流、会话、Cookie）只在 base 留**一个**取底层对象的入口（如 `CHttpRequestUtils#getServletRequestAttributes`）；调用处用 `val` 承接、不 import 容器包，其余场景一律走抽象层方法。
- **容器选型点集中**：适配模块的直接依赖只出现在要选边的模块（`ctool4j-spring`、`ctool4j-spring-security`）；业务模块不因取容器类型而声明它，需要时经依赖链传递即可。
- **唯一例外（容器无关方法仍留适配层）**：某抽象层方法是子类的**覆写扩展点**、必须保持 `protected` 时（如 `CAbstractWebAuthFilter#doFilterInternal(CHttpRequest, CHttpResponse, CFilterChain)`）不能上移到 base 的接口——接口方法只能是 `public`，加宽可见性会破坏既有子类的覆写；此情形允许适配层各留一份默认实现，并在类 javadoc 的「已知限制与取舍」写明理由。
- 两侧**取值不同**的常量不能放 base（例：`RequestDispatcher.ERROR_EXCEPTION` 两侧分别是 `javax.servlet.error.exception` 与 `jakarta.servlet.error.exception`），只能落在适配层同名类上；下游引用同名常量，切档位即切值。
- 抽象层方法只声明容器无关的异常（`CServletException`、`IOException`），不引入 `ServletException`。
- 适配模块若使用日志门面（`@CustomLog`），须显式声明 `ctool4j-core` 依赖（`ctool4j-http-base` 不传递 core）。
- **业务模块（含测试）不得出现 `javax.servlet` / `jakarta.servlet` 的 import**——判断标准是"是否 import"，javadoc 里解释两栈时提及包名不算。自查：
  `grep -rnE '^\s*import (javax|jakarta)\.servlet' --include=*.java ctool4j-parent`，命中**必须只落在适配模块的 `src/main/java-jdk8` / `src/main/java-latest` 源目录内**（测试一律不落这两个目录，见下）。
  - 主代码：用抽象层类型（`CHttpRequest`/`CHttpResponse`/`CFilterChain`）。
  - 测试：用 ①Spring Mock（`MockHttpServletRequest`/`MockHttpServletResponse`/`MockFilterChain`，其实现随 Spring 版本自动切换 servlet 包，源码零 import）②适配层同名常量（`CHttpServletRequest.ERROR_STATUS_CODE`）③需要"验证交互"时 mock 这些 Spring 类型（`mock(MockFilterChain.class)`），`verify(...)` 照常可用。
  - 反例（四类）：`mock(FilterChain.class)`、`Mockito.mock(HttpServletRequest.class)`、`RequestDispatcher.ERROR_STATUS_CODE`、以及**覆写 Servlet 版 `doFilterInternal`**（那是"绕过抽象层骨架"，`CAbstractWebAuthFilter` 子类应覆写抽象层版本、多数字类连覆写都不需要）。
- **两侧类型不同的能力（会话、Cookie、上传分片、二进制流…）的取舍准则**：
  - 能**低成本统一**的纳入抽象层——Cookie 用自有包装类型（`ICCookie` + `CCookie`）、会话用 `ICHttpSession` + 适配层 `CHttpSession`、二进制流用 **JDK 父类型**（`InputStream`/`OutputStream`）；收益是使用方零 Servlet 依赖、切栈零改动。
  - 返回类型**无法低成本统一**的暂不纳入（`Part`、`ServletContext`、`HttpUpgradeHandler`）——强行包装会让抽象层成为新的兼容负担。
  - 判断口径：**入参/返回是否只需"搬运字段或原样透传"**——是则可包装；若还要暴露第二层对象图（如 `ServletContext`）或与业务无关的 SPI，则不包装。
  - 包装类型放 base（接口用 `IC` 前缀、实现用 `C` 前缀）；适配器做**字段映射**，映射逻辑因容器类型不同无法下沉 base，两侧同构各一份即可。
- **抽象层加能力的落点**：抽象层需要新能力时，加到 `ctool4j-http-base` 的接口（`CHttpRequest`/`CHttpResponse`/`CFilter` 等）并在**适配器同步实现两侧**；能用既有抽象层方法表达的，不要为省事去解包底层对象。
- **批量改文件前先确认行尾**：本仓库行尾**不统一**（同模块内既有 LF 也有 CRLF），按 `` `n `` 拼替换串会在 CRLF 文件上静默不生效。先测（`ReadAllText` 后统计 `\r\n` 与孤立 `\n`），或直接用正则 `\r?\n`。
- **档位专属源码目录**：少数类在两档位下必须用不同的底层 API（Servlet 容器、HttpClient 4/5、SLF4J 1/2、Bean Validation 等），无法用同一份源码兼容。全仓只有一种形态——**追加**：`src/<main|test>/java` 放公共类，档位目录放档位专属类；jdk8 档位追加 `java-jdk8`，其余档位追加 `java-latest`。根脚本按目录存在与否自动追加（`build.gradle.kts` 的「档位专属源码目录」段）。
  - **两个档位目录之间可以同包同名**（那是同一个类的两档实现，永不共存，如 `ctool4j-core` 主源的 `CHttpClientUtils`——HC4 / HC5 的 API 差异，或 `ctool4j-core` 测试的 `CClassUtilsTests`——JDK 8 专有样本类）；档位目录与公共目录之间**不得**同包同名（互斥硬约束，见下）。
  - jdk8 档位完全不读 `java-latest`，反之亦然——新增档位目录不影响另一档位的既有产物。
  - **标准源目录只有三个**：`java`（公共类）与 `java-jdk8` / `java-latest`（档位专属类）。Java 源码落在三者之外属结构错误（配置期校验，见下）；全部主源码都在档位目录（无公共类）也合法（如 `ctool4j-logback` 的 `CMdcLogback`）。
  - **同一源集最终纳入的多个源码目录里，任一全限定名只能出现一次**。两个目录都放"公共类"，或把某类只写在一侧（另一档位编译期直接缺类），都属违规。不互斥的后果有且只有两种，且都不可接受：① 同名重复——同一份代码多份副本，靠人工逐文件对齐**必然漂移**；② 错位——某类只落在 `java-latest`，jdk8 档位 `compileJava` 当场缺类，而"只跑最新 LTS 档"的习惯会把它漏掉。
  - **机器校验**：根脚本的 `assertNoDuplicateJavaSources` 在 `afterEvaluate`（源集定稿后）比对**这一档实际纳入的**多个源码目录的全限定名，命中重复即 `GradleException`。判据用"源文件相对路径去扩展名"当全限定名（Java 的公开类型与文件同名），只看路径、不读文件内容。
  - 不能用"srcDir 追加 + exclude 同名文件"实现互斥：Gradle 的 `exclude` 对**全部** srcDir 生效，会把专属目录里的同名文件一并排除、类彻底消失（已实测踩坑）。追加形态天然不需要它——同全限定名的两份落在互不相交的档位目录，同一次编译只挂其一。
  - **无档位差异的逻辑不复制进镜像两侧**：镜像对的两侧只承载"必须随档位分叉"的差异；无档位差异的逻辑下沉公共基类/公共类只写一份（如 `CMdcLogback` 的 deque 存储下沉 `ctool4j-log-base` 的 `CMdcDequeAble`，两侧实现纯增量）。
- **同名两份不可避免时：按"档位目录互斥"承载**：当同一全限定名在两侧**都必须存在**（如 mybatis-plus 3.5.17 起 `IService` / `ServiceImpl` 从 `extension.service` 迁到 `spring.service`，两坐标不能共存；SS 5.7 / 7、HC4 / HC5、SLF4J 1.7 / 2.0、javax / jakarta 同理），互斥不能靠"改类名"（避免同名等于改名，会把耦合转移到调用方），要靠**让两份落在互不相交的档位目录、由根脚本按档位只挂其一**：
  - **当前镜像对清单**（`java-jdk8` ↔ `java-latest` 成对同包同名）：
    - `ctool4j-core`：`CHttpClientUtils`（HttpClient 4 / 5）
    - `ctool4j-logback`：`CMdcLogback`（SLF4J 1.7 / 2.0；本模块主源无公共类）
    - `ctool4j-mybatis-base` 的 `spi` 适配层：`IService` / `CMybatisPlusSpi` / `CMybatisPlusServiceImpl`（MP `extension.service` / `spring.service`）
    - `ctool4j-web` 的 validation：`CRequired` / `CNotRequired` / `CRequiredValidator`（javax / jakarta Bean Validation）
    - `ctool4j-spring-security`：`CSecurityConfiguration`（SS 5.7 / 7）
    - `ctool4j-http-base`：容器落地六类（javax / jakarta Servlet）
    - `ctool4j-spring-base`：容器落地八类（javax / jakarta Servlet）
    - `ctool4j-spring-security-base`：容器落地三类（javax / jakarta Servlet）
  - **镜像关系是人工约定**：`assertNoDuplicateJavaSources` 只查"同一档纳入的多个目录"之间的重复；镜像对的两份**永不编进同一档**，机器从路径集合判定不了"谁该有谁"，**不查镜像**。改动后必须按「归一化比对自检」自查（见下「改档位镜像目录必须同步另一侧」）。
  - **其余 mybatis 模块一律单源**：`ctool4j-mybatis` 与 `-33` / `-34` 只有 `src/main/java`，**不得**再出现第二个源目录，也不得 `srcDir` 指向别的模块——版本差异已在 `ctool4j-mybatis-base` 的 `spi` 适配层收敛，容器差异已由 `ctool4j-web` 的 `@CRequired` 等中立类型收敛。
  - **中性全限定名是关键**：`spi.IService` / `spi.CMybatisPlusSpi` / `spi.CMybatisPlusServiceImpl` 同名同包，被绑定的 MP 坐标藏在类体内，于是 `ICService.class`、`CServiceImpl.class` 里**不出现任何 MP 包名**，一份 `ctool4j-mybatis-base` jar 可被两侧共用；下游只用 jar，不用源码覆盖。
  - **`getEntityClass()` 解析留在 base 公共源**：读 `entityClass` 字段（3.5.16 起私有）、`currentModelClass()`（3.5.16 起删除）都不跨版本；改走"沿父类链取第二个泛型实参"对四个版本都成立，且与包名无关，故写在 base 公共源目录的单份 `CServiceImpl` 里，`spi` 适配层两侧保持零逻辑。
- **改镜像对的档位目录后要核两问**：① 两侧相对路径集合是否仍互为镜像（`diff <(cd <模块>/src/main/java-jdk8 && find . -name "*.java" | sort) <(cd <模块>/src/main/java-latest && find . -name "*.java" | sort)` 应为空）；② 逐文件比对时差异是否只落在侧别专属内容（包名、API 调用）与已登记的真档位差异（见下「两侧同文的判定口径」）。`doc/design/mybatis/version-adapter.adoc` 记录了 mybatis 侧逐条差异的依据。
- **`-33` / `-34` 只在 jdk8 档位存在**：latest 档的 `ctool4j-mybatis-base` jar 是 `spring.service` 侧，与 3.3 / 3.4 的 `extension.service` 不同侧，无从共存；由 `settings.gradle.kts` 的 `jdk8OnlyModuleNames` 在非 jdk8 档位**不注册**（不是"注册后跳过"，所以最新档的 `gradle projects` 里看不到它们）。
- **`.cnb.yml` 的流水线本体只写一份，JDK 档位靠 env 接入**：整个档位的配置是单文件内的锚点 `.jdk-build`，`push` 数组里每个档位只写 `- <<: *jdk-build` + 自己那份 `env`（`JDK_VERSION` 必填、`JDK_TOOLCHAIN_PKG` 选填），stages 脚本里**不得**出现「某个档位单独走一段」的分支——档位差异只能落在 env 上。新增第三个 JDK 版本时，只加一条 `- <<: *jdk-build` 和它的 env，锚点一个字都不改。写法同 `cc332030/maven` 的 `cnb/publish.yml`（平台**不支持跨文件使用 YAML 锚点**，`!reference` 只能整值替换、没法在引用结果上再合并 per-档位的 env，故共用与「一处定义」只能同文件完成，不要抽成 include 模板）。另注意 `<<:` 合并不做深合并：档位自己那份 `env` 会把锚点的 `env` **整个**覆盖掉，故不要给锚点写「默认 env」——未定义的变量在脚本里空展开即可。 **Gradle 依赖缓存卷按 JDK 档位分组**：`volumes` 里的缓存卷写三段式 `${CNB_REPO_NAME}-gradle-caches-jdk${JDK_VERSION}:/root/.gradle/caches:copy-on-write`（`<group>:<path>:<type>`，group 带 `${JDK_VERSION}`），jdk8 与最新 LTS 两侧的依赖解析结果各存各的；不要改回不带版本的共享卷——两侧依赖坐标不同，共享会互相污染、缓存频繁失效。写法同 `cc332030/maven` 的 `cnb/publish.yml`。 **不要 include `cc332030/gradle` 的 `cnb/publish.yml` / `publish-and-rerun-with-jdk8.yml` 替换本文件**：那两份只 publish 不 verify（`publish` 不依赖 `test`/`javadoc`，单测与 javadoc 一条不跑），低版本档位又靠 foojay 现场下载工具链（本平台解归档必失败），且各档位在同一 job 内串行、无隔离；模板的 init 脚本还挂了 `mavenLocal()`（本项目明令不用，见下）。理由与对比全文写在 `.cnb.yml` 末尾「为什么不复用 gradle 仓库的发布模板」。
- **CI 的 JDK 8 用发行版包，两条「自动/自建下载」的路都不要走**：8 档位在 env 里写 `JDK_TOOLCHAIN_PKG: openjdk-8-jdk-headless`，由共用的 prepare stage 装到 `/usr/lib/jvm/java-8-openjdk-amd64`（由 Gradle 工具链自动探测认到），verify-and-publish stage 再固定 `-Porg.gradle.java.installations.auto-download=false`——缺了当场报"没找到"，而不是先下 100MB 再撞解包失败。**不要改回**：① 交给 foojay 在配置期下载；② 自建「curl + `sha256sum -c` + tar」脚本。两者都卡在同一个事实：**本平台 runner 上解 JDK 归档必失败**（归档 100MB、gzip 与 490 个条目均完好，tar 一路 `Cannot mkdir/open: Function not implemented`，已在 /tmp、/root、卷、/workspace 逐个复现），Gradle 据此报 `Unpacked JDK archive does not contain a Java home`、配置期即失败且报错里看不出真实原因；换来的只是"校验很严"但过不去。共用锚点的 verify-and-publish **所有档位一律 `unset JAVA_TOOL_OPTIONS`**（不为省下类共享收益给某个档位留分支）：镜像带的是 OpenJ9 专用参数（`-XX:+PortableSharedCache`、`-Xshareclasses=...`），只要该档位另装了工具链，apt 装的是 HotSpot、不认 `-Xshareclasses`，而它不是 `-XX` 前缀、`-XX:+IgnoreUnrecognizedVMOptions` 兜不住，JVM 一启动就 `Could not create the Java Virtual Machine`；Gradle 会把它传给 test/javadoc fork 出的进程。
- **CI 环境缺什么就用 apt 在 prepare 装齐，不跳过、也不为绕开缺件改写脚本**：构建镜像 `ibm-semeru-runtimes:open-25-jdk`（Ubuntu 基础镜像）**不带 `python3`**，`python3 script/sum-tests.py` 会以 `sh: 1: python3: not found` 退出 127——Gradle 已 BUILD SUCCESSFUL、整条流水线却判失败；共用的 `prepare` 因此一律装 `python3`，档位另需工具链时把它写进 `JDK_TOOLCHAIN_PKG`（8 档位即 `openjdk-8-jdk-headless`）由同一条 apt 命令一并装上，装完核一遍版本/路径。**不要改成这两种形态**：① 写「缺了就跳过」的分支（校验手段从未执行、输出却是绿的）；② 把既有脚本改写成不依赖该缺件的版本（如把 `sum-tests.py` 改成 sh + `awk`）——缺件该补环境，不该让工具去迁就环境。新增 CI 步骤前先确认所用命令在该镜像里存在，缺就一并装进 prepare。
- **`.cnb.yml` 不再 include 共用发布流水线，两条各有其因**：① `cc332030/maven` 的 `cnb/publish.yml` 跑 `mvnw`，Gradle 树里没有；② `cc332030/gradle` 的发布模板理由见上一条。**GitHub 镜像（`cc332030/git` 的 `cnb/mirror.yml`）已接回**：此前摘掉是因为镜像侧按分支裸 `git push`、不带 `--force`，而本仓 `dev` 历史被 squash 过（`--force` 推的），两边已分叉，接回会在 `mirror` stage 报 `non-fast-forward` 把整条流水线拖红；上游现已改为对 `dev` 强推（`operation/mirror/node/lib/runtime/push-options.js` 的 `isForcePushBranch`/`--force`），前置满足，故在 `.cnb.yml` 顶部 `include` 该模板，随 dev / main 推送同步。
- **改动后必须真验证**：跑 `gradle build`（覆盖编译、单测与 javadoc 生成）；只跑 `compileJava` 或只跑目标模块会漏掉跨模块调用方与 javadoc 错误。依赖源 `MAVEN_CENTRAL` 单源在根 `gradle.properties`（留空走 `mavenCentral()`），临时换源用同名环境变量或 `-P` 覆盖——它高于该文件；**不得**在 `build.gradle.kts`、`.cnb.yml` 里另配一份。插件解析源不读该文件：`buildSrc` 是独立 included build、读不到根属性，镜像与门户静态声明在 `buildSrc/build.gradle.kts`（改镜像即改那一处）。日志落 `tmp/build/gradle-*.log` 便于回溯，验证结论（含失败用例数、跳过的检查）如实报告，不得把"未验证"说成"已通过"。用例数从 `target*/*/test-results/test/TEST-*.xml` 汇总、不要把数字手写进文档：jdk8 档在 `target-8/build-8`、最新 LTS 档在 `target/build`。
- **新增模块要两处登记**：（1）在模块目录放 `build.gradle.kts`（`settings.gradle.kts` 递归发现，无需改 settings）；（2）`ctool4j-dependencies/build.gradle.kts` 的 `ctool4jArtifacts` 清单登记（版本由根脚本统一给定，使用处不写版本）。漏第 2 处会让下游依赖解析失败（BOM 里没有该构件）；聚合/父 pom 也要放 `build.gradle.kts`（内容为注释即可），否则整个子树不会被发现。
- **模块的纳入由档位决定（三类白名单）**：适配模块已不拆侧，故**不再按 `-javax`/`-jakarta` 后缀过滤模块**；`settings.gradle.kts` 只保留两份白名单——① `javaxOnlyModuleNames`（`ctool4j-doc-openapi2`：其 javax 依赖来自第三方 Springfox，无法靠自身换源目录切到 jakarta），非 jdk8 档位排除；② `jdk8OnlyModuleNames`（`ctool4j-mybatis-33`、`ctool4j-mybatis-34`：依赖 3.3.x / 3.4.x 的 `extension.service` 包名，而 latest 档的 adapter jar 是 `spring.service` 侧，两者无从共存），非 jdk8 档位**不注册**。两份名单都是**字面量模块名集合**（不做后缀推导），新增同口径模块时按同一位置登记并补注释说明"为什么不能在两档共存"。
- **构建布局与"按档位分组"**：根 `build.gradle.kts` 承担全仓统一配置（等价 Maven 父 pom 继承：工具链、编译/测试选项、sources/javadoc jar、发布），按**目录归属**分组注入公共依赖——`ctool4j-parent/ctool4j-component` 子树 → component 档（另有 `ctool4j-spring-pom` / `ctool4j-mybatis-pom` 两个子档：这两个聚合 pom 自身带 provided 依赖，会传给其子模块）、`ctool4j-processor-pom` 子树 → processor 档；各模块 `build.gradle.kts` 只声明本模块专属依赖。聚合/父 pom 只发布 pom，BOM 用 `java-platform`。
- **依赖版本对齐 Maven 语义**：上游 BOM 用 `enforcedPlatform`（= Maven `dependencyManagement` 以 BOM 为准，而非 Gradle 默认的"冲突取最高版本"）；本项目在版本目录里**显式覆盖**且与上游 BOM 同名的构件，须在根脚本用 `cAlignModuleVersion` 对齐（现有 lombok、guava 两项），否则会被上游 BOM 拉回。
- **发布 pom 的 `<parent>` 由目录归属推导注入**（`CGradlePublishUtils`）；聚合/父 pom 的 `<dependencies>` / `<build>` 配置不注入（构建期职责已由根脚本承担），唯一例外是 `ctool4j-boot-parent`——额外注入了 spring-boot-maven-plugin 配置（它对外是业务应用的 Maven 父 pom）。
- **发布到私服走 `maven-publish`，地址与凭据只来自 `NEXUS_*` 环境变量**（`NEXUS_SNAPSHOT_URL` / `NEXUS_RELEASE_URL` / `NEXUS_USERNAME` / `NEXUS_PASSWORD`）：地址与凭据**不得写进仓库**，仓库也只在配了地址时注册（凭据缺失交给发布任务如实报错，不静默跳过）。`isSnapshot` 按**版本号后缀**判定（迁移前 Maven 的 `distributionManagement` 即按 `-SNAPSHOT` 分流）。CI 由 `.cnb.yml` 的 `verify-and-publish` stage 注入：`dev` / `main` 推送时**每个档位各发各的坐标**（jdk8 档 `x.y.z-jdk8-SNAPSHOT`、最新 LTS 档 `x.y.z-SNAPSHOT`，漏一侧另一侧使用方就取不到），凭据是 `${CNB_TOKEN_USER_NAME}` + 密钥仓库的 `${CNB_TOKEN_ARTIFACTORY}`（**不是**流水线内置的 `${CNB_TOKEN}`，那一个只带制品读权限、推包必 403）；`publish` 紧跟在同一个 stage 的 `build` + `sum-tests.py` 之后，验证不过不发布。
- **javadoc 的 doclint 只关 `missing` 组**（根脚本 `tasks.withType<Javadoc>`）：用 `-Xdoclint:all,-missing`，**不得**写成 `-Xdoclint:none`、也不得整套打开。`missing` 组（`no comment`、`no @param for <T>`、`use of default constructor, which does not provide a comment`）是 JDK 17+ 才补严的，同一份源码在 JDK 8 上跑不出这些；迁移前 Maven 固定在 JDK 8（当时 `.cnb.yml` 的 `jdk-version: 8`，Gradle 树里改由 `JDK_VERSION` 档位决定），故这些告警从未出现，最新 LTS 档一跑就是 440 条（380 条属该组），会把真正该看的 reference 类问题淹掉。反过来 `-Xdoclint:none` 连悬空 `{@link}` 也放行——那种页面里是一段坏链接，`{@link}` 指向私有嵌套类（如 `CBeanUtils` 的 `ToMapPlan`）正是这一类，遇到用 `{@code}` 而非 `{@link}`。
- **改档位镜像目录必须同步另一侧**：同一模块内 `java-jdk8` ↔ `java-latest` 的同名文件除侧别专属字样外应**完全一致**。两份副本靠人工维护、会漂移（本仓库曾出现 7 个副本滞后），故改动后必须自查。改完后按下式自查，差异应为空：

  ```bash
  # 归一化侧别专属字样后逐文件比对，输出两侧不一致的文件
  # <模块目录> 下应有 src/main/java-jdk8 与 src/main/java-latest 成对镜像
  mod='<模块目录>'
  diff -r "$mod/src/main/java-jdk8" "$mod/src/main/java-latest" | sed 's/javax/SIDE/g; s/jakarta/SIDE/g' | grep -v '^[0-9]' | head
  # 更严谨：逐文件读全量文本、把侧别字样归一化后比对（行首 `
` 也须先去掉）
  ```

- **两侧同文的判定口径（自检的适用边界）**：
  - **侧别专属**字样（`javax.servlet` 一类的 import、「本份承 javax 包」一类措辞）随侧别替换；**两侧成对提及**（同一处同时出现两个词，如「javax 与 jakarta」「`RequestDispatcher.ERROR_EXCEPTION` 两侧分别是 …」）在两侧保持**同一份原文**——用"整体互换/全量替换"的脚本同步会把双提及写成「jakarta 与 jakarta」，而归一化自检恰好看不出这种坏损。
  - **不得在 javadoc 里硬编码另一侧的源目录名**（如某一侧写「与同模块的 `src/main/java-latest` 一份同包同名」）：归一化把两侧目录名都替成同一符号，自检看不出；且两侧都这么写时必然有一侧写反。需要指代另一侧时用**与侧别无关的措辞**（「与同模块的另一侧源码目录」）。
  - 两侧文件**行尾须一致**（按 `.gitattributes` 一律 LF）：行尾差异会被归一化比对报成"内容漂移"（本仓库实测：2 个 spring 侧文件因 javax 侧 CRLF / jakarta 侧 LF 而误报）。
  - 自查范围是 **`src/main`**；适配模块的测试只有一份（`src/test/java`），断言写在中立类型（`CHttpServletRequest.ERROR_STATUS_CODE` 一类）上，不随侧别分叉，也不参与两侧比对。依赖侧别实现的测试（如 `ctool4j-web` 的 validator 用例）落在 `src/test/java-jdk8` / `src/test/java-latest`，同按镜像对维护。
  - **允许的真档位差异（不属漂移，不得"修平"）**：两侧因底层 API 能力不同而必须分叉时，各自写各自那份，**不要为了对齐而把另一侧也改成错的形式**。这类副本是"必须存在"的，别把它当成待消除的重复。当前清单：
    - `CHttpServletResponse#setStatus(int, String)`：Servlet 6.0（jakarta）已移除该 API，故 **`java-latest` 份不覆写**（沿 `CHttpResponse` 的 `default` 降级为仅设状态码），**`java-jdk8` 份保留覆写**以透传状态消息。
    - `CErrorController` 的 `ErrorController` import：Boot 4 起由 `org.springframework.boot.web.servlet.error` 迁至 `org.springframework.boot.webmvc.error`，故 **`java-latest` 份 import 后者**、`java-jdk8` 份 import 前者（两侧均为无方法标记接口）。
    - `CMdcLogback`（ctool4j-logback）：SLF4J 2.0 起 `MDCAdapter` 新增 `pushByKey` / `popByKey` / `getCopyOfDequeByKey` / `clearDequeByKey`，jdk8 档位的 SLF4J 1.7 接口没有它们；**`java-latest` 份在 `java-jdk8` 份基础上纯增量补齐**，无档位差异的 deque 存储下沉 `CMdcDequeAble`。
    - `ctool4j-http` 的 `CHttpServletRequestTests` / `CHttpServletResponseTests` 的 `getCookies_mapsAllFields` / `addCookie_mapsAllFields`：
      Servlet 6.0（jakarta）把 `Cookie#setVersion` / `#setComment` 标为待移除**且不再保存取值**（读回恒为 `0` / `null`），
      故 **`java-jdk8` 份断言写回后读到的 `1` / `"c"`**、**`java-latest` 份断言恒为 `0` / `null`**——两侧钉的是各自容器的真实语义，别把它当漂移修平。
    - **`JAVA_HOME_8` / `JAVA_HOME_LATEST` 与 `JAVA_HOME_PATHS`**：本机双 JDK 的位置（`JAVA_HOME_PATHS` 以 `File.pathSeparator` 分隔多个候选），供 `gradle.properties` 本地配置。**仅本地验证用**，CI 由流水线提供档位 JDK。
    新增此类差异时**在同一提交内补登到本清单**（否则下一轮的归一化自检会把它当漂移重复报出）。
- **servlet-api 依赖只有一份**：适配模块只声明一个 `lib("servlet-api")`，由版本目录按档位取坐标（jdk8 → `javax.servlet:javax.servlet-api`，其余 → `jakarta.servlet:jakarta.servlet-api`），声明为 optional。不再有"两侧 pom 依赖同构"的人工核对项。
- **下沉/迁移方法时用例同迁**：方法下沉 base 后，其单元测试一并迁到该 base 模块的 `src/test`；base 模块没有 servlet-api，用例只 mock 抽象层类型（`CHttpRequest`/`CHttpResponse`），接口的 `default` 方法要用 `thenCallRealMethod()` 才会跑到真实实现（mock 默认不执行默认方法）；容器相关的用例留在适配模块的 `src/test/java`（单份，断言只碰中立类型，两档位都会跑）。

- **桥接方法一律走动态分派**：桥接里调用抽象层方法时写普通调用（`preHandle(...)`），**不得**写 `IXxx.super.preHandle(...)`——后者直接调基层契约的默认实现、**绕过实现类的覆写**，下游覆写失效且不会报错。唯一例外是「Spring 侧为抽象方法、必须给默认值」的场景（如 `ResponseBodyAdvice#supports`）。

## 测试约定

- 命名 `被测类名 + Tests`（复数 `s`，如 `CCorsUtilsTests`；全仓 `*Tests` 269 个 vs `*Test` 2 个），置于 `src/test/java` 下**与被测类相同的包**。
- 框架统一 JUnit 5（`org.junit.jupiter`，269 个测试类全覆盖），断言用 **JUnit 自带的 `Assertions.*`**（`assertNotNull`/`assertEquals`/`assertThrows`/`assertArrayEquals`…）——**不引入 AssertJ / Hamcrest**（全仓 0 使用）；Mockito 仅在确需打桩处按需使用。
- Spring 容器 / Web 场景用 Spring Mock（`MockHttpServletRequest`/`MockHttpServletResponse` 等，22 处）；需要走抽象层时经适配器包装（`CHttpServletRequest.of(...)`）。
- 测试里出现的静态状态（工具类静态配置等）必须在 `@AfterEach` 还原，避免用例间相互污染。
- 实现类迁移时**测试随实现一起迁**（`git mv`），不做"实现搬走、测试留在原模块"。

## 代码注释与版本

- 主代码类/接口的 javadoc 统一按六小节组织（全仓既有风格，**按类实际情况取舍，无内容的小节不留空标题**）：
  `能力目录`、`设计要点`、`兜底设计`、`适用范围`、`不适用与边界场景`、`已知限制与取舍`。
- 每个主代码类/接口**必须**有 `@since` 与 `@version`：新增类从 `1.0` 起；**改动既有类时递增 `@version`**（如 `1.2 → 1.3`），未改动的类保持原值、不批量刷版本。
- 类 javadoc 首段用 `<p>Description: 类名</p>`，其后按需接概述段。方法 javadoc 的 `@param`/`@return`/`@throws` 与签名一致，不写与实现重复的废话注释。

## 统一响应结构

- 对外返回统一响应结构时**优先使用 `CStrResult`**（`com.c332030.ctool4j.definition.model.result.impl`，实现 `ICStrResult`）：
  签名暴露 `ICStrResult` 等 `IC*Result` 契约，构造用实现类（`CStrResult`）。
- **错误响应体一律走 `CStrResult`**（如 `CStrResult.error(HttpStatus, message)`）：异常处理器、安全处理器（未认证/访问拒绝）、过滤器与拦截器的写出处，全项目保持同一种错误体结构，**不新造响应 DTO**。
- 需要非字符串数据时用同族实现（`CIntResult`、`CIntMsgResult`），不新增结果基类、不绕开 result 包自建返回结构。

## Spring 配置

- @Bean 的方法名以 `c` 作为固定前缀
- 配置属性（`@ConfigurationProperties`）的 Bean 由 **ctool4j-spring 全局注册**：其 `@ConfigurationPropertiesScan` 扫描 `com.c332030.ctool4j`（`@CSpringBootApplication` 亦已开启该扫描），故各模块的属性类只声明 `@ConfigurationProperties` 即可，**不重复声明** `@EnableConfigurationProperties`（依赖链中已含 ctool4j-spring，属性绑定天然生效）

## Lombok

- 项目在根目录 `lombok.config` 全局配置 `lombok.toString.callSuper=call`、`lombok.equalsAndHashCode.callSuper=call`：继承场景下 lombok 自动在 `toString`/`equals`/`hashCode` 中包含父类字段，子类**无需**再显式标注 `@ToString(callSuper=true)`/`@EqualsAndHashCode(callSuper=true)`（标注属冗余，禁止新增）
- 全局配置 `lombok.fieldDefaults.defaultPrivate=true`：字段默认 private（显式 `public`/`protected` 字段不受影响）
- 全局配置 `lombok.addLombokGeneratedAnnotation=true`：lombok 在其生成的成员（getter/setter、构造器、`equals`/`hashCode`/`toString`、Builder 等）上标注 `@lombok.Generated`（**`CLASS` 保留**），供 JaCoCo/PIT 等按字节码分析的工具识别并**排除自动生成代码**，覆盖率/变异统计只计手写逻辑（对齐远端 `specs/general/testing.adoc`「覆盖率统计须排除自动生成的代码（lombok 生成…）」）。要点：
  - 标记写在 `.class` 字节码里，**不要求**源码引用 lombok、也**不要求**注解类出现在运行时（lombok 为 `provided`）：工具按注解**简单名** `Generated` 匹配即可排除；反之**运行时反射读该注解读不到**（`CLASS` 保留），需要运行时读注解的场景不适用。
  - 按简单名匹配 ⇒ **同名即排除**：手写方法不得标注任何简单名为 `Generated` 的注解（含 `javax.annotation.Generated`、`javax.annotation.processing.Generated`、自定义 `@Generated`），否则会被一并排除在统计之外。
  - 接入 JaCoCo/PIT 时无需再手工排除 lombok 生成代码（本配置已提供标记）；未接入覆盖率/变异工具时，该配置不产生统计效果。
- 接口中声明 `void setXxx(...)` 会与链式访问器（`@Accessors(chain = true)`）冲突：生成的 setter 返回 `this`，无法重写 `void` 方法，实现类编译失败。约束与例外见「命名前缀 - 纯字段接口」。

## Java 反射（项目自有方法句柄工具）

- 反射操作优先使用 `CMethodHandleUtils`：访问字段（getter/setter）、调用方法、构造对象等反射操作一律优先使用 `CMethodHandleUtils` 提供的现成方法句柄（字段 getter/setter、方法、构造器），避免直接使用 `Field#get/set`、`Method#invoke`、`Constructor#newInstance` 等原生反射调用；`CMethodHandleUtils` 没有现成的方法时，可在其中补充后再使用。识别特征：代码中出现 `field.get/set`、`method.invoke`、`constructor.newInstance` 等直接反射调用，应改用 `CMethodHandleUtils` 对应方法句柄（如 `getGetterHandle/getSetterHandle/getHandle`），再用 `handle.invoke/invokeExact` 执行
- 方法句柄获取按调用频次选择（判定口径）：**一次性**（获取语句只执行一次，句柄由调用方长期持有、存入自身缓存或闭包）用生成版 `toXxxHandle`/`toHandle`，**不进句柄缓存**；**多次访问**（同一 `Field`/`Method`/`Constructor` 会被反复获取且句柄不被调用方持有）用缓存版 `getXxxHandle`/`getHandle`；频次不可知（对外公共 API）默认缓存版。判定细则与 `getXxxHandleAsType` 的缓存边界见 `CMethodHandleUtils` 的「API 选用（一次性 / 多次访问）」

## 语法糖（C 工具类）

使用本项目提供的 C 工具类替代原生重复写法，统一代码风格。以下为本项目约定的 C 工具类统一用法（主代码与测试代码同等适用）。

### 集合（List / Set）

- 创建集合：
  - 空集合用 `CList.of()` / `CSet.of()` / `CMap.of()`
  - 指定大小用 `CCollUtils.newList/newSet/newLinkedSet/newMap/newLinkedMap`
  - 可变参数创建用 `CList.of(...)` / `CSet.of(...)`（自动过滤 null，返回不可变集合）
- 过滤：`collection.stream().filter(predicate).collect(...)` 换成 `CCollUtils.filter(collection, predicate)`
  - 过滤 null → `CCollUtils.filterNull(collection)`
  - 过滤非空字符串 → `CCollUtils.filterString(collection)`
  - 按转换后的 key 过滤 → `CCollUtils.filterKey(collection, convert)`
- 转换（map）：`stream().map(f).filter(p).collect(toList()/toSet())` 换成 `CCollUtils.convert(...)` / `convertSet(...)`（默认过滤 null）
- List 转 Map：`stream().collect(Collectors.toMap(...))` 换成 `CCollUtils.toMap(coll, toKey[, toValue][, mergeFunction])`
- 分组：`Collectors.groupingBy(...)` 换成 `CCollUtils.groupingBy(coll, keyFn)`
- 拼接：`stream().collect(...)` 合并元素换成 `CCollUtils.concat/concatOne`，逐个判空 add 换成 `addIgnoreNull/addIgnoreEmpty/addIgnoreBlank`、`addAllIgnoreNull`
- 判空保护：`CCollUtils.defaultEmpty`、`first`、`last`、`get`、`size`、`contains`
- 按 key 去重：`CStreamUtils.distinctByKey(keyFn)`（作 filter 参数）

### Map

- 键/值转换：`entrySet().stream().collect(...)` 换成
  - 只转键 → `CMapUtils.mapKey(map, keyMapper)`
  - 只转值 → `CMapUtils.mapValue(map, valueMapper)`
  - 键值都转 → `CMapUtils.map(map, keyMapper, valueMapper)`
- 过滤：`entrySet().stream().filter(...).collect(...)` 换成 `CMapUtils.filter(filterKey/filterValue)(map, predicate)`
- 合并多个 Map：`CMapUtils.merge(maps...)`（默认取 first）或 `CMapUtils.merge(mergeFunction, maps...)`
- 判空写入：`CMapUtils.put(map, k, v)`、`computeIfAbsent(map, key, supplier/function)`

### Optional

- 空安全链式：`COpt.ofNullable(x).map(f).orElse(d)`
- 集合/字符串判空：`COpt.ofEmptyAble(...)`；空白字符串判断：`COpt.ofBlankAble(...)`

### 参数校验（有效性判断）

- 参数校验（判 null / 判空白 / 判空集合、Map、数组）统一使用 `CValidUtils`（`com.c332030.ctool4j.core.validation.CValidUtils`，`ctool4j-core`）的 `isValid` / `isNotValid`，按类型自动分发：字符串按 blank、集合/`Iterable`/Map/数组按 empty、其他对象按 null；有效性判断不再手写 `x == null`、`StringUtils.isBlank`、`CollUtil.isEmpty` 等逐类型判空，也不再引入其他有效性判断工具（本条范围限有效性判断，不含断言式校验等场景）
- 调用注意：传入具体类型变量（由重载自动匹配）；传 `null` 字面量会因多重载歧义而编译失败
- `CValidateUtils` 已废弃（`@Deprecated`）：新代码不得使用，一律改用 `CValidUtils`
- 存量代码不做一次性全量替换：随代码变更（改动到相关代码时）逐步迁移；未改动处的既有写法不作为问题处理

## 已知问题登记与 review 豁免

- **登记落点**：影响依赖升级的已知不兼容问题（当前面向 Spring Boot 2.x → 3.x / JDK 17）统一登记在 `doc/compatibility.adoc`——该文件是这类**已知问题的唯一登记处**，条目须带可执行的处置（或处理方案）与状态（`待处理` / `已修复` / `待评估`）。
- **review 豁免**：已在 `doc/compatibility.adoc` 登记的条目，code review 时**不再作为问题提出**（依远端 code review 规范的 `KNOWN` 归类：仅留痕、不进入待处理问题序列）。这类问题受当前基线版本约束、无法立即修复，反复提出只挤占注意力而不产生行动。
- **豁免边界**：豁免仅限「已登记」的条目——未登记的新问题须正常提出；已登记条目的影响面或结论有变化时，先在同一处更新该条目，再按新状态 review。

## 与远端规范的差异（项目覆盖）

- **变更日志仅在用户明确要求时登记**（覆盖远端 `specs/general/doc-design.adoc`「版本与变更记录 - 同提交同步与完成定义」）：远端要求"改动源文件时其 changelog 条目须在本提交中一并更新，只改一侧视为未完成"；本项目调整为——**仅在用户明确要求时追加 `CHANGELOG.adoc` 条目，日常改动不写本文件**，不因"改了代码"顺手补一行。
  - 覆盖理由：日常改动逐条登记与源文件 javadoc、`git log` 大量重复，条目噪音会掩盖真正的对外变更。
- **类间互引只做「测试 → 源」单向**（覆盖远端 `specs/general/doc-design.adoc`「类间关系与双向引用」中"源类标注其各类测试类"一项）：主代码类注释**不得**用 `@see`/`{@link}` 指向测试类——javadoc 的类路径不含测试源，未解析的 `@see` 会使 javadoc 构建失败（已实测：退出码 1）；主代码需要提及时用 `{@code 测试类名}` 纯文本。反向（测试类用 `@see` 标注源类）照常执行。

  - **类级 javadoc 承载方案取舍（六小节）**（覆盖远端 `specs/general/doc-design.adoc`「信息归属」中"方案取舍、兜底、适用范围、已知限制归独立设计文档；类级文档注释不写方案取舍"一项）：本项目把 `能力目录`、`设计要点`、`兜底设计`、`适用范围`、`不适用与边界场景`、`已知限制与取舍` 六小节写在**类 javadoc** 里（无内容的小节不留空标题）。
    - 覆盖理由：本项目以类为最小交付单位、模块文档只做汇总（见项目类型声明触发的 `doc-tool`）；类级取舍若放独立文档，会与实现脱节、读代码时看不到。

## 语言目标

主代码与测试代码统一以 **Java 8** 为目标版本（项目事实）：禁用 `List.of`/`Map.of` 等目标版本不支持的新语法糖；语言层面的规则见远端 Java 相关规范（`specs/stack/java.adoc`、`specs/stack/java-syntax.adoc`），此处仅记录本项目的目标版本取值。
