package com.zj.gyl.windy.services.entity

/**
 * 流水线定义，对应 GET /v1/devops/pipeline/{serviceId}/list 返回的 PipelineBO 子集。
 */
class PipelineDto(
    var pipelineId: String = "",
    var pipelineName: String = "",
    var serviceId: String? = null,
    var pipelineType: Int = 0,
    var pipelineStatus: Int = 0,
    var scope: String? = null,
    var stage: String? = null
) {

    override fun toString(): String = pipelineName.ifBlank { pipelineId }
}
