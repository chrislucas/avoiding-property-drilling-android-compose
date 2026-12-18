package com.br.avoidingpropertydilling.labs.drillinglab.testing

import androidx.compose.runtime.Composer
import androidx.lifecycle.ViewModel
import java.lang.reflect.Method

/**
 * Lê a ASSINATURA dos composables no bytecode e conta o que entra por parâmetro:
 * - [Signature.callbacks]: lambdas comuns (`onX: (...) -> Unit`);
 * - [Signature.slots]: lambdas @Composable (o compilador acrescenta um Composer ao tipo);
 * - [Signature.viewModels]: parâmetros que são ViewModel.
 *
 * É o instrumento que transforma "a assinatura está poluída" num número testável.
 */
object SignatureProbe {

    data class Signature(val name: String, val callbacks: Int, val slots: Int, val viewModels: Int)

    /** [fileClass] é a classe que o Kotlin gera para o arquivo: "pacote.ArquivoKt". */
    fun of(fileClass: String): List<Signature> = of(Class.forName(fileClass))

    fun of(type: Class<*>): List<Signature> = type.declaredMethods
        .filter { it.isComposable() }
        .map { it.toSignature() }
        .sortedBy { it.name }

    fun callbacks(fileClass: String): Map<String, Int> = of(fileClass).associate { it.name to it.callbacks }

    private fun Method.isComposable() =
        !isSynthetic && '$' !in name && parameterTypes.any { it == Composer::class.java }

    private fun Method.toSignature(): Signature {
        val functions = parameterTypes.indices.filter { Function::class.java.isAssignableFrom(parameterTypes[it]) }
        val slots = functions.count { Composer::class.java.name in genericParameterTypes[it].typeName }
        return Signature(
            name = name,
            callbacks = functions.size - slots,
            slots = slots,
            viewModels = parameterTypes.count { ViewModel::class.java.isAssignableFrom(it) },
        )
    }
}
