# Trae小学AI错题系统完整开发指引.txt
```
# 小学AI智能错题管理系统一期项目 · Trae全流程开发完整指引文档
## 文档说明
本文档为项目唯一开发标准，前后端代码、技术栈、配置、第三方密钥、业务逻辑、存储方案、模型调用规则全部以此文档为准。Trae 必须100%遵守所有约束，禁止擅自降级框架、虚构页面、新增二期功能、硬编码密钥、删减存储实现。
存储规则：图片/PDF文档默认本地磁盘存储，抽象统一存储接口，完整预留 MinIO 对象存储实现，通过yml配置一键切换底层存储，上层业务无感知。

## 一、本地参考资源（页面唯一基准，严禁编造页面）
### 1.1 前端原型本地目录
E:\java\AI\20260627\1\borontask01_Vue3PrototypeDesign-main
强制约束：
1. 全部页面、组件、按钮、弹窗、筛选、图表、图片上传交互，以目录内真实Vue/路由/组件源码为准；
2. 开发第一步必须遍历读取全部原型文件，输出真实页面清单，禁止脑补、新增不存在页面；
3. 前端页面视觉、交互1:1复刻原型，不得擅自删减模块、修改交互逻辑。

### 1.2 一期需求规范MD文档路径
E:\java\AI\20260627\1\小学AI智能错题管理系统｜一期产品原型设计文档（可直接对照改需求）.md
### 一期功能边界划分
#### 必须实现（一期MVP）
图片上传预处理、qwen-vl-ocr图文公式识别、AI结构化错题解析、错题CRUD、多条件筛选检索、批量操作、艾宾浩斯1/3/7天复习任务、PDF批量导出打印、学情可视化图表、本地磁盘默认文件存储、完整MinIO存储预留、MySQL+Redis持久缓存。
#### 完全禁止开发（二期增值功能，全程屏蔽）
多账号登录、用户角色权限、家校消息通知、会员付费、AI举一反三、个性化每日学习计划、公共习题库、消息推送、微服务、RabbitMQ、分布式部署。

## 二、后端强制技术栈（不可修改、降级）
1. JDK：JDK 21 及以上，全局开启 --enable-preview 预览特性
2. 核心框架：Spring Framework 6 + SpringBoot 3.5.x
3. JDK21 新特性强制落地，淘汰旧API：
   - VirtualThread 虚拟线程：所有HTTP请求、AI异步调用、文件IO统一使用虚拟线程，废弃固定线程池；
   - ScopedValue 完全替代 ThreadLocal，传递请求ID、日志链路、上下文；
   - StructuredTaskScope 结构化并发：用于OCR识别+AI解析并行、多维度统计并行查询；
4. ORM：MyBatis-Plus 4.x
5. 数据库：MySQL 8.0
6. 缓存：Redis
7. 文件存储分层架构（核心要求）
   - 顶层抽象接口 StorageService，统一上传/删除/获取访问URL；
   - 双实现类：LocalStorageImpl（默认激活）、MinioStorageImpl（完整预留实现）；
   - Spring @ConditionalOnProperty 根据配置自动装配存储实现；
   - 数据库统一存储 file_key 标识，本地存相对路径，MinIO存objectKey；
8. PDF工具：PDFBox 生成错题打印文件；
9. AI平台：阿里云百炼 + 京东云Coding Plan 双模型分层调用；
10. 包规范：全程 Jakarta EE 9+，彻底移除所有 javax 相关包；
11. 编译配置：pom.xml、启动类开启预览特性，spring.threads.virtual.enabled=true 启用虚拟线程Web容器。

## 三、第三方服务完整配置（全部写入yml，禁止代码硬编码）
### 3.1 阿里云百炼（OCR专用 + 高精度兜底模型）
api-key: sk-8a195c3c108c4acdb8a2b97ca24f861b
视觉OCR固定模型：qwen-vl-ocr（唯一图片识别方案，不可替换）
兜底文本模型：qwen3.7-plus-latest
备选低成本文本模型：deepseek-v4-flash

### 3.2 京东云 Coding Plan（主力错题解析模型）
api-key：pk-cb95e9da-5178-412d-a46b-b384ab947436
BaseURL：https://modelservice.jdcloud.com/coding/openai/v1
主力模型：DeepSeek-V3.2
接口规范：完全兼容 OpenAI 请求/响应格式
开关：ai.jd-coding.enable=true 默认启用京东模型为主力

### 3.3 Redis 缓存配置
地址端口：47.97.124.176:6379
密码：redis2026!
db：0
用途：缓存知识点字典、当日复习任务、AI临时上下文、高频统计数据

### 3.4 MySQL 业务数据库
地址端口：47.97.124.176:3306
库名：errorbook
账号：dwx956097
密码：mysql2026!
一期7张核心数据表：
stu_user、error_question、error_ai_analysis、error_status、review_task、knowledge_dict、study_stat_day

### 3.5 application.yml 完整配置模板
spring:
  threads:
    virtual:
      enabled: true
  datasource:
    url: jdbc:mysql://47.97.124.176:3306/errorbook?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&allowMultiQueries=true
    username: dwx956097
    password: mysql2026!
    driver-class-name: com.mysql.cj.jdbc.Driver
  redis:
    host: 47.97.124.176
    port: 6379
    password: redis2026!
    database: 0
    timeout: 3000ms

# 文件存储配置：local默认，minio预留切换
storage:
  type: local
  local:
    upload-base-path: ./upload
    access-prefix: /file/local
  minio:
    endpoint:
    access-key:
    secret-key:
    bucket-name: error-book
    access-prefix: /file/minio

# AI双模型平台配置
ai:
  aliyun-bailian:
    api-key: sk-8a195c3c108c4acdb8a2b97ca24f861b
    ocr-model: qwen-vl-ocr
    backup-text-model: qwen3.7-plus-latest
    cheap-text-model: deepseek-v4-flash
  jd-coding:
    enable: true
    api-key: pk-cb95e9da-5178-412d-a46b-b384ab947436
    base-url: https://modelservice.jdcloud.com/coding/openai/v1
    main-model: DeepSeek-V3.2

## 四、文件存储层强制开发规范
1. 新建包 com.errorbook.storage，存放存储接口与实现；
2. 顶层接口 StorageService 定义方法：uploadFile、deleteFile、getAccessUrl、batchDelete；
3. LocalStorageImpl：自动创建本地upload目录，UUID重命名文件防覆盖，返回本地访问路径；
4. MinioStorageImpl：完整实现MinIO上传、删除、预览，仅 storage.type=minio 时实例化；
5. 统一文件访问接口 /file/**，转发至对应存储实现输出文件流，前端无感知底层存储；
6. PDF临时文件写入本地缓存目录，增加定时清理过期临时文件逻辑；
7. 一期默认本地存储，MinIO仅完整预留代码，无需强制对接测试。

## 五、AI模型调用链路与强制规则
### 5.1 完整业务执行链路
1. 前端上传图片 → 调用统一 StorageService 上传，默认本地磁盘存储，返回可访问URL；
2. 虚拟线程异步调用阿里云 qwen-vl-ocr，提取纯文本题干 + LaTeX数学公式；
3. StructuredTaskScope 并行组装小学专用约束Prompt；
4. 优先调用京东 Coding Plan DeepSeek-V3.2 解析题干；
5. 三层容错降级触发条件，自动切换阿里云 qwen3.7-plus-latest 重试：
   - 模型返回JSON格式错乱、关键字段缺失；
   - 返回知识点不在本地 knowledge_dict 字典内；
   - 接口超时、平台调用异常；
6. 校验通过后结构化数据入库 error_ai_analysis；
7. 艾宾浩斯算法自动生成/更新 review_task 复习任务；
8. 前端渲染错题详情、复习列表、统计图表。

### 5.2 Prompt 强制输出约束（DeepSeek通用）
1. 严格遵循人教版小学1-6年级课标，语言简单易懂，禁止超纲、奥数拓展；
2. 数学步骤拆分至最小计算单元，禁止跳步；
3. 仅输出纯JSON字符串，无任何前言、后缀、Markdown、解释文字；
4. JSON固定字段不可缺失：
{
  "knowledge": "知识点名称",
  "error_type": "粗心计算/概念不清/审题失误/思路缺失",
  "solve_steps": ["分步解题文本"],
  "tip": "易错提醒内容"
}

### 5.3 模型选型红线
1. qwen-vl-ocr 唯一视觉识别模型，京东Coding Plan无图像能力，不可替换；
2. 默认主力 DeepSeek-V3.2，qwen3.7-plus-latest 仅做降级兜底；
3. 禁止使用qwen-vl-max、Qwen-Math作为主力解析模型。

## 六、严格固定开发执行步骤（顺序不可颠倒、不可跳过）
### 步骤1：解析本地原型与需求文档（第一条执行指令）
任务红线：严禁编造页面、虚构交互，所有页面信息以本地磁盘原型真实Vue源码为准。
读取两份本地参考资料完整解析，作为项目唯一开发基准：
1. 前端原型目录：E:\java\AI\20260627\1\borontask01_Vue3PrototypeDesign-main
遍历目录下全部vue页面、路由文件、公共组件源码，如实输出原型内真实存在的完整页面清单，逐个梳理每个页面包含的模块、按钮、弹窗、表单、筛选、图片上传、图表、列表交互逻辑，禁止虚构任何页面。
2. 需求规范MD文档：E:\java\AI\20260627\1\小学AI智能错题管理系统｜一期产品原型设计文档（可直接对照改需求）.md
完整提取一期功能边界、7张核心数据库表结构、系统模块划分、RESTful接口规范、项目验收标准、禁止开发的二期功能清单、文件存储规则：默认本地磁盘存储，抽象StorageService预留完整MinIO切换实现。

输出解析总结，包含三部分：
1. 原型真实页面完整清单（原型内实际存在的文件名）；
2. 每个页面对应所需后端接口列表；
3. 一期允许实现功能、强制排除二期功能汇总；
后端技术栈锁定：JDK21+、Spring6、SpringBoot3.5，启用虚拟线程、ScopedValue、结构化并发等JDK21预览新特性，文件存储默认本地、完整预留MinIO对象存储。
后续所有前后端开发严格遵循本次解析结果，禁止擅自增删页面、新增超出一期范围的功能。

### 步骤2：生成SpringBoot3.5后端完整项目（步骤1解析完成后执行）
双重开发依据：步骤1输出的原型真实页面解析结果 + 本地一期需求MD文档，禁止凭空新增页面、多余接口。
后端强制技术约束：
1. JDK 21，pom配置开启--enable-preview预览特性；
2. Spring Framework6 + SpringBoot3.5.x，Jakarta全套规范，清除javax包；
3. 并发改造强制落地：
   - Web容器开启虚拟线程处理所有HTTP请求；
   - ScopedValue存储请求链路上下文，完全移除ThreadLocal；
   - OCR、AI解析、多统计查询等并行场景使用StructuredTaskScope结构化并发；
4. 文件存储层强制实现：
   - 抽象统一StorageService顶层接口；
   - LocalStorageImpl默认激活，本地磁盘文件存储；
   - MinioStorageImpl完整实现，通过storage.type配置开关切换，使用@ConditionalOnProperty条件装配；
   - 统一文件访问接口 /file/**，业务层不区分存储类型；
5. 项目包名 com.errorbook，分层结构：config、controller、service/impl、mapper、entity、dto/vo、util、constant、storage（存储实现包）；
6. 输出完整pom.xml、application.yml（完整填充本文档所有数据库、Redis、AI密钥、storage存储配置）、7张业务表MySQL建表SQL、实体类、控制器、业务层、全套工具类、存储实现类；
7. 接口统一前缀 /api/v1，RESTful规范，接口、入参、返回VO字段完全匹配原型真实页面的数据渲染需求，不生成冗余接口；
8. 业务仅一期单用户模式，无登录鉴权；举一反三、学习计划、会员、微服务、消息队列等二期功能全部不实现；
9. 必须实现工具集：图片矫正预处理、统一StorageService文件上传删除、qwen-vl-ocr调用工具、京东DeepSeek/阿里云百炼AI封装工具、艾宾浩斯1/3/7天复习算法、PDF批量导出工具；
10. 统一全局返回体、全局异常处理器、Jakarta参数校验、日志链路追踪，适配JDK21虚拟线程上下文传递；
11. 内置AI容错降级逻辑，京东模型解析失败自动切换阿里云qwen3.7-plus重试；
12. 代码附带完整中文注释，可直接编译运行，启动时自动校验MySQL、Redis、AI平台连通性，本地存储目录自动创建。

参考文件路径：
原型目录：E:\java\AI\20260627\1\borontask01_Vue3PrototypeDesign-main
需求文档：E:\java\AI\20260627\1\小学AI智能错题管理系统｜一期产品原型设计文档（可直接对照改需求）.md
全程以原型真实页面为准，不得虚构页面、功能；文件默认本地存储，MinIO完整预留实现。

### 步骤3：生成完整Vue3前端工程（后端项目生成完毕后执行）
唯一页面标准：本地原型目录内真实Vue源码，禁止捏造、新增页面，同步遵守一期需求MD约束。
原型路径：E:\java\AI\20260627\1\borontask01_Vue3PrototypeDesign-main
前端技术栈：Vue3 + Vite + Vant4 + Pinia + Axios + ECharts
开发强制规则：
1. 仅复刻原型目录真实存在的页面，页面布局、按钮、弹窗、筛选、图表、交互逻辑1:1还原原型源码，不擅自增减模块；
2. 封装src/api请求层，全部对接步骤2产出SpringBoot3.5后端 /api/v1 接口，前后端字段完全对齐，文件上传接口统一调用后端通用上传接口，无需区分本地/MinIO；
3. 统一<script setup>语法，移动端自适应布局，柔和护眼样式适配小学生；
4. 复用原型公共组件逻辑，封装全局loading、空状态、图片上传通用组件；
5. 仅开发一期规定功能，所有二期相关功能、页面全部不实现；
6. 输出完整路由配置、Pinia全局状态、通用工具函数，可直接联调后端。
配套需求文档：E:\java\AI\20260627\1\小学AI智能错题管理系统｜一期产品原型设计文档（可直接对照改需求）.md
任何页面新增、修改必须以原型真实源码为基准，禁止自行虚构页面。

### 步骤4：单页面修复/微调专用指令（页面和原型存在偏差时使用）
修改红线：仅修改原型中真实存在的页面，禁止编造不存在页面。
参考资料：
原型目录：E:\java\AI\20260627\1\borontask01_Vue3PrototypeDesign-main
需求文档：E:\java\AI\20260627\1\小学AI智能错题管理系统｜一期产品原型设计文档（可直接对照改需求）.md
待修改页面（填入原型内真实vue文件名）：【此处填写页面文件名】
开发要求：逐行对照原型源码还原页面全部交互、表单、展示字段，接口复用现有SpringBoot3.5后端/api/v1接口，不新增二期相关功能、不新增不存在页面；文件上传逻辑复用后端统一Storage存储能力，前端无感知底层存储类型。

## 七、全局开发红线（所有步骤强制遵守，违反即返工）
1. 页面约束：一切页面以本地原型真实Vue文件为准，禁止AI脑补、编造页面；
2. 功能约束：严格区分一期/二期，二期增值功能全程屏蔽不开发；
3. 存储约束：必须抽象统一StorageService，默认本地磁盘实现，完整编写MinIO实现类，通过yml配置切换，禁止写死存储介质；
4. Java特性约束：必须使用JDK21预览特性（虚拟线程、ScopedValue、结构化并发），淘汰ThreadLocal、老式线程池；
5. 版本约束：Spring6 + SpringBoot3.5，JDK最低21，禁止降级SpringBoot2、JDK8/17；
6. 配置约束：所有密钥、数据库、Redis、AI连接信息、存储配置统一存放yml，禁止硬编码至Java代码；
7. AI模型约束：OCR固定qwen-vl-ocr，主力京东DeepSeek-V3.2，qwen3.7-plus仅降级兜底；
8. 接口约束：后端接口数量、字段完全贴合前端原型页面渲染需求，不冗余开发；
9. 参考源约束：每一步开发同时绑定本地原型目录+本地需求MD文档双份依据，缺一不可；
10. 并发约束：所有异步IO、AI调用统一使用JDK21虚拟线程，禁止自定义ThreadPoolExecutor。

## 八、一期项目验收标准（全部满足才算开发完成）
1. 前端所有页面视觉、交互逻辑与本地原型文件1:1完全匹配，无缺失、无新增功能；
2. 完整业务闭环：图片上传→OCR文字识别→AI结构化解析→错题入库→自动生成复习任务→复习标记更新周期→PDF导出→学情图表渲染；
3. 文件存储验收：
   - 默认本地模式：图片、PDF正常写入本地upload目录，访问链接正常可预览下载；
   - MinIO代码完整存在，切换storage.type=minio后可无缝切换对象存储，业务代码无需改动；
4. MySQL、Redis远程连接稳定，所有业务数据、文件标识持久化不丢失；
5. AI容错降级逻辑生效，京东模型解析异常自动切换阿里云模型重试；
6. JDK21新特性全部落地，Web请求、AI异步任务使用虚拟线程，无老式线程池代码；
7. PDF导出排版适配A4打印，批量导出无缺图、乱码；
8. 性能达标：图片上传+OCR识别≤3s；AI解析接口响应≤5s；页面首次加载≤1s；
9. 无阻塞性BUG，流程流畅，小学生可独立操作所有页面功能。直接打开、发给Trae使用。
```