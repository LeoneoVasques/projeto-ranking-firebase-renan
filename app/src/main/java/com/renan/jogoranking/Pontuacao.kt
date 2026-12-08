package com.renan.jogoranking

/**
 * Representa um resultado salvo no Firebase Realtime Database.
 * Os valores padrão são obrigatórios para o Firebase converter o JSON em objeto.
 */
data class Pontuacao(
    val id: String = "",
    val nome: String = "",
    val pontos: Int = 0
)

