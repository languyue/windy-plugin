<!-- Keep a Changelog guide -> https://keepachangelog.com -->

# windy-plugin Changelog

## [Unreleased]

## [1.2.1] - 2026-12-23

### 新增特性

- 需求、缺陷、任务列表支持展示名称、状态、优先级、创建时间与停滞时间
- 流水线页面支持按服务查看执行记录，展示状态、流水线、分支、阶段、耗时与执行时间
- 支持在插件内选择流水线与分支触发运行，并支持取消运行中的执行记录
- 支持创建代码变更，可使用固定前缀自动建分支或已有分支，并关联需求、缺陷或工作项
- 新增工作项创建弹框
- 新增 AI 助手入口面板

### 优化

- 重构登录页与业务主界面为 IDEA 原生风格，适配明暗主题与 HiDPI
- 使用高清 SVG 品牌 Logo，支持明暗主题自动切换
- 服务层补充请求超时、错误日志与登录失效处理
- 新增插件 Logo，适配 IDE 明暗主题与 JetBrains Marketplace 展示

### 兼容性

- 支持 IDEA 2023.2 ~ 2026.3

## [1.2.0] - 2026-12-23

### 新增特性

- 需求、缺陷、任务列表支持展示名称、状态、优先级、创建时间与停滞时间
- 流水线页面支持按服务查看执行记录，展示状态、流水线、分支、阶段、耗时与执行时间
- 支持在插件内选择流水线与分支触发运行，并支持取消运行中的执行记录
- 支持创建代码变更，可使用固定前缀自动建分支或已有分支，并关联需求、缺陷或工作项
- 新增工作项创建弹框
- 新增 AI 助手入口面板

### 优化

- 重构登录页与业务主界面为 IDEA 原生风格，适配明暗主题与 HiDPI
- 使用高清 SVG 品牌 Logo，支持明暗主题自动切换
- 服务层补充请求超时、错误日志与登录失效处理

### 兼容性

- 支持 IDEA 2023.2 ~ 2026.3

## [1.0.1]

### 新增特性

- 支持查看用户关联服务以及流水线
- 支持刷新流水线状态
- 支持触发流水线

### 修复问题

- 修改默认登录判断逻辑
- 修改用户提示方式

## [1.0.0]

### 新增特性

- 支持用户登录
- 支持用户查看以及修改缺陷、需求、工作项状态
- 支持添加工作项

[Unreleased]: https://github.com/zhijianfree/windy-plugin/compare/v1.2.1...HEAD
[1.2.1]: https://github.com/zhijianfree/windy-plugin/compare/v1.2.0...v1.2.1
[1.2.0]: https://github.com/zhijianfree/windy-plugin/compare/v1.0.1...v1.2.0
[1.0.1]: https://github.com/zhijianfree/windy-plugin/compare/v1.0.0...v1.0.1
[1.0.0]: https://github.com/zhijianfree/windy-plugin/commits/v1.0.0
