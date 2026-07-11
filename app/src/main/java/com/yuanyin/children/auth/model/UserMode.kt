package com.yuanyin.children.auth.model

enum class UserMode(
    val apiValue: String,
    val displayLabel: String,
) {
    Child(apiValue = "child", displayLabel = "儿童版"),
    Elder(apiValue = "elder", displayLabel = "老人版"),
    ;

    companion object {
        fun fromApiValue(value: String?): UserMode? = entries.firstOrNull { it.apiValue == value }
    }
}
