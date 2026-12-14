package com.example.banggaiterkini

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable data object Main : NavKey

@Serializable data class ArticleDetail(val articleId: Long) : NavKey

@Serializable data object AboutRedaksi : NavKey
