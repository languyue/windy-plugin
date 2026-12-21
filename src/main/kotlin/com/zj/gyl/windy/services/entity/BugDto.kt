package com.zj.gyl.windy.services.entity

class BugDto(
    var bugId: String,
    var bugName: String,
    var createTime: Long,
    var status: Int,
    var level: Int = 0
) {
}