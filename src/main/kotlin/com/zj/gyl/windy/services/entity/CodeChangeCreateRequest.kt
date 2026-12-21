package com.zj.gyl.windy.services.entity

/**
 * 创建代码变更请求体，对应 POST /v1/devops/pipeline/change。
 * branchType：default 表示固定前缀分支（不存在时由后端自动创建），custom 表示使用仓库已有分支。
 * relationType：1 需求 / 2 缺陷 / 3 工作项，未关联时 relationId、relationName 传空串。
 */
class CodeChangeCreateRequest(
    var changeName: String,
    var changeDesc: String,
    var branchType: String,
    var changeBranch: String,
    var relationType: Int,
    var relationId: String,
    var relationName: String,
    var serviceId: String
)
