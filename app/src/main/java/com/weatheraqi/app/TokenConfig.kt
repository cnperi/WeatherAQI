package com.weatheraqi.app

private const val PLACEHOLDER_TOKEN = "replace_with_your_waqi_token"

fun isTokenConfigured(rawToken: String): Boolean {
    val trimmed = rawToken.trim()
    return trimmed.isNotEmpty() && trimmed != PLACEHOLDER_TOKEN
}
