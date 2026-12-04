package com.ogos.apprandomizador.core.data

enum class OracleInitialSource { CLASSIC, LAST, CUSTOM }

data class OracleSourcePreference(
    val mode: OracleInitialSource = OracleInitialSource.CLASSIC,
    val customId: Long? = null,
    val lastId: Long? = null,
) {
    val initialId: Long? get() = when (mode) {
        OracleInitialSource.CLASSIC -> null
        OracleInitialSource.LAST -> lastId
        OracleInitialSource.CUSTOM -> customId
    }
}
