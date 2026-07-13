package com.yuanyin.children.auth.model

enum class UserMode(
    val apiValue: String,
    val displayLabel: String,
    val modeLabel: String,
) {
    Child(apiValue = "child", displayLabel = "儿童版", modeLabel = "儿童模式"),
    Elder(apiValue = "elder", displayLabel = "老人版", modeLabel = "老人模式"),
    ;

    companion object {
        fun fromApiValue(value: String?): UserMode? = entries.firstOrNull { it.apiValue == value }
    }
}
