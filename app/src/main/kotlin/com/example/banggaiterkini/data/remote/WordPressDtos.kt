package com.example.banggaiterkini.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class WpRenderedDto(
    val rendered: String = "",
)

@Serializable
data class WpAuthorDto(
    val id: Int = 0,
    val name: String = "Redaksi",
)

@Serializable
data class WpMediaDto(
    val id: Long = 0,
    @SerialName("source_url")
    val sourceUrl: String = "",
    val caption: WpRenderedDto? = null,
)

@Serializable
data class WpTermDto(
    val id: Int = 0,
    val name: String = "",
    val taxonomy: String = "",
)

@Serializable
data class WpEmbeddedDto(
    val author: List<WpAuthorDto>? = null,
    @SerialName("wp:featuredmedia")
    val featuredMedia: List<WpMediaDto>? = null,
    @SerialName("wp:term")
    val terms: List<List<WpTermDto>>? = null,
)

@Serializable
data class WpPostDto(
    val id: Long,
    val date: String = "",
    val link: String = "",
    val title: WpRenderedDto = WpRenderedDto(),
    val content: WpRenderedDto = WpRenderedDto(),
    val excerpt: WpRenderedDto = WpRenderedDto(),
    val categories: List<Int> = emptyList(),
    @SerialName("_embedded")
    val embedded: WpEmbeddedDto? = null,
)

@Serializable
data class WpCategoryDto(
    val id: Int,
    val name: String = "",
    val count: Int = 0,
    val slug: String = "",
)
