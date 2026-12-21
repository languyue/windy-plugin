package com.zj.gyl.windy.services.entity

/**
 * 执行流水线请求体，对应 POST /v1/devops/pipeline/{pipelineId}。
 * paramList 为空时 Gson 默认不序列化该字段，后端沿用默认参数。
 */
class PipelineExecuteRequest(
    var serviceId: String,
    var branch: String,
    var paramList: Map<String, Any>? = null
)
