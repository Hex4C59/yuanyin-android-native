package com.yuanyin.children.profile.model

data class UserProfile(
    val id: Int,
    val name: String,
    val phoneNumber: String,
    val avatarUrl: String,
    val sex: String,
    val province: String,
    val birthday: String,
    val burdenType: String,
)
