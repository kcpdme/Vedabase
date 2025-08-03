package com.kcpd.vedabase.data.model

data class CantoInfo(
    val cantoNumber: String,
    val cantoName: String?,
    val textIndex: TextIndex? = null // Keep original TextIndex for compatibility
)
