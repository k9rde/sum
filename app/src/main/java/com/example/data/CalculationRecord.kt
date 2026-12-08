package com.example.data

data class CalculationRecord(
    val id: String = java.util.UUID.randomUUID().toString(),
    val expression: String,
    val result: String,
    val mode: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class CustomMacro(
    val id: String = java.util.UUID.randomUUID().toString(),
    val label: String,
    val expression: String
)
