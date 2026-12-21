package com.zj.gyl.windy.services.entity

/**
 * 流水线执行记录，对应 GET /v1/devops/pipeline/histories 返回的 PipelineHistoryBO 子集。
 */
class PipelineHistoryDto(
    var historyId: String? = null,
    var pipelineId: String? = null,
    var pipelineName: String? = null,
    var serviceId: String? = null,
    var stage: String? = null,
    var branch: String? = null,
    var pipelineStatus: Int = 0,
    var currentStageName: String? = null,
    var stageTotal: Int? = null,
    var stageDone: Int? = null,
    var commitId: String? = null,
    var commitUser: String? = null,
    var commitMessage: String? = null,
    var artifactVersion: String? = null,
    var startTime: Long? = null,
    var endTime: Long? = null,
    var duration: Long? = null,
    var triggerType: Int? = null,
    var createTime: Long? = null
)
