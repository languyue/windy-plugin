package com.zj.gyl.windy.services.entity

class ServiceDto(var serviceId: String, var serviceName: String, var priority: Int) {

    override fun toString(): String {
        return serviceName
    }
}
