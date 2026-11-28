package com.ogos.apprandomizador.features.randomize.ui.component

// Interpolação linear entre chaves; abaixo da 1ª chave usa o 1º valor,
// acima da última usa o último.
internal fun ramp(keys: FloatArray, values: FloatArray, x: Float): Float {
    if (x <= keys.first()) return values.first()
    if (x >= keys.last()) return values.last()
    var i = 1
    while (x > keys[i]) i++
    val t = (x - keys[i - 1]) / (keys[i] - keys[i - 1])
    return values[i - 1] + (values[i] - values[i - 1]) * t
}

// Como ramp(), mas acima da última chave segura em `beyond` (não no último valor)
internal fun rampBeyond(keys: FloatArray, values: FloatArray, beyond: Float, x: Float): Float =
    if (x > keys.last()) beyond else ramp(keys, values, x)
