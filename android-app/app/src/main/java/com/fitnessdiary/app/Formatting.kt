package com.fitnessdiary.app

internal fun Double.formatWeight(): String =
    if (this % 1.0 == 0.0) toLong().toString() else toString()
