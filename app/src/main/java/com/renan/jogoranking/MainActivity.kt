package com.renan.jogoranking

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class MainActivity : AppCompatActivity() {

    // Pontuação da rodada atual: fica apenas na memória do celular até tocar em "Salvar".
    private var pontuacaoAtual = 0

    // Referência principal no Firebase: nó "pontuacoes" onde todos os registros ficam guardados.
    private val referenciaPontuacoes = FirebaseDatabase.getInstance().getReference("pontuacoes")

    // Lista usada para exibir o ranking na tela e guardar os objetos completos (com ID).
    private val listaRanking = mutableListOf<Pontuacao>()
    private lateinit var adapterRanking: ArrayAdapter<Pontuacao>
    private var rankingListener: ValueEventListener? = null

    // Componentes da tela
    private lateinit var etNomeJogador: EditText
    private lateinit var tvPontuacaoAtual: TextView
    private lateinit var btnDiminuir: Button
    private lateinit var btnAumentar: Button
    private lateinit var btnSalvar: Button

    private lateinit var etIdSelecionado: EditText
    private lateinit var etNomeEditar: EditText
    private lateinit var etPontosEditar: EditText
    private lateinit var btnCorrigir: Button
    private lateinit var btnApagar: Button

    private lateinit var tvStatusRanking: TextView
    private lateinit var lvRanking: ListView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        vincularComponentes()
        configurarListaRanking()
        configurarBotoesRodada()
        configurarBotoesCrudFirebase()
        observarRankingEmTempoReal()
    }

    override fun onDestroy() {
        super.onDestroy()
        rankingListener?.let { referenciaPontuacoes.removeEventListener(it) }
    }

    private fun vincularComponentes() {
        etNomeJogador = findViewById(R.id.etNomeJogador)
        tvPontuacaoAtual = findViewById(R.id.tvPontuacaoAtual)
        btnDiminuir = findViewById(R.id.btnDiminuir)
        btnAumentar = findViewById(R.id.btnAumentar)
        btnSalvar = findViewById(R.id.btnSalvar)

        etIdSelecionado = findViewById(R.id.etIdSelecionado)
        etNomeEditar = findViewById(R.id.etNomeEditar)
        etPontosEditar = findViewById(R.id.etPontosEditar)
        btnCorrigir = findViewById(R.id.btnCorrigir)
        btnApagar = findViewById(R.id.btnApagar)

        tvStatusRanking = findViewById(R.id.tvStatusRanking)
        lvRanking = findViewById(R.id.lvRanking)
    }

    private fun configurarListaRanking() {
        adapterRanking = object : ArrayAdapter<Pontuacao>(
            this,
            R.layout.item_ranking,
            listaRanking
        ) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val view = convertView ?: layoutInflater.inflate(R.layout.item_ranking, parent, false)
                val item = listaRanking[position]

                val tvPosicao = view.findViewById<TextView>(R.id.tvItemPosicao)
                val tvNome = view.findViewById<TextView>(R.id.tvItemNome)
                val tvId = view.findViewById<TextView>(R.id.tvItemId)
                val tvPontos = view.findViewById<TextView>(R.id.tvItemPontos)

                tvPosicao.text = when (position) {
                    0 -> "🥇"
                    1 -> "🥈"
                    2 -> "🥉"
                    else -> "${position + 1}º"
                }
                tvNome.text = item.nome
                tvId.text = "ID: ${item.id}"
                tvPontos.text = "${item.pontos} pts"

                return view
            }
        }
        lvRanking.adapter = adapterRanking

        // Ao tocar em um item da lista, preenche os campos de edição/exclusão com o registro escolhido.
        lvRanking.setOnItemClickListener { _, _, position, _ ->
            val item = listaRanking.getOrNull(position) ?: return@setOnItemClickListener
            etIdSelecionado.setText(item.id)
            etNomeEditar.setText(item.nome)
            etPontosEditar.setText(item.pontos.toString())
            mostrarMensagem("Selecionado: ${item.nome} (${item.pontos} pts)")
        }
    }

    private fun configurarBotoesRodada() {
        // Aumenta a variável local (não altera o Firebase).
        btnAumentar.setOnClickListener {
            pontuacaoAtual++
            atualizarTextoPontuacao()
        }

        // PARTE 1: Diminui a variável local sem permitir valores negativos.
        btnDiminuir.setOnClickListener {
            if (pontuacaoAtual > 0) {
                pontuacaoAtual--
                atualizarTextoPontuacao()
            } else {
                mostrarMensagem("A pontuação já está em zero!")
            }
        }

        // CREATE: Cria um novo registro no Firebase em pontuacoes/<novoId>.
        btnSalvar.setOnClickListener {
            val nome = etNomeJogador.text.toString().trim()
            if (nome.isEmpty()) {
                mostrarMensagem("Digite o nome do jogador antes de salvar.")
                return@setOnClickListener
            }

            val novoId = referenciaPontuacoes.push().key
            if (novoId == null) {
                mostrarMensagem("Erro ao gerar identificador no Firebase.")
                return@setOnClickListener
            }

            val novaPontuacao = Pontuacao(
                id = novoId,
                nome = nome,
                pontos = pontuacaoAtual
            )

            referenciaPontuacoes.child(novoId).setValue(novaPontuacao)
                .addOnSuccessListener {
                    pontuacaoAtual = 0
                    atualizarTextoPontuacao()
                    etNomeJogador.text.clear()
                    mostrarMensagem("Pontuação salva no ranking!")
                }
                .addOnFailureListener { erro ->
                    mostrarMensagem("Erro ao salvar: ${erro.message}")
                }
        }
    }

    private fun configurarBotoesCrudFirebase() {
        // PARTE 2 (UPDATE): Atualiza apenas um registro existente em pontuacoes/<id>.
        btnCorrigir.setOnClickListener {
            val id = etIdSelecionado.text.toString().trim()
            val novoNome = etNomeEditar.text.toString().trim()
            val novosPontos = etPontosEditar.text.toString().trim().toIntOrNull()

            if (!idEhValido(id)) {
                mostrarMensagem("Informe um ID válido (sem . # $ [ ] /).")
                return@setOnClickListener
            }
            if (novoNome.isEmpty()) {
                mostrarMensagem("Informe o novo nome.")
                return@setOnClickListener
            }
            if (novosPontos == null || novosPontos < 0) {
                mostrarMensagem("Informe uma pontuação válida (0 ou maior).")
                return@setOnClickListener
            }

            val refRegistro = referenciaPontuacoes.child(id)
            refRegistro.get()
                .addOnSuccessListener { snapshot ->
                    if (!snapshot.exists()) {
                        mostrarMensagem("Registro não encontrado para esse ID!")
                        return@addOnSuccessListener
                    }

                    val dadosAtualizados = mapOf(
                        "id" to id,
                        "nome" to novoNome,
                        "pontos" to novosPontos
                    )
                    refRegistro.updateChildren(dadosAtualizados)
                        .addOnSuccessListener {
                            limparCamposEdicao()
                            mostrarMensagem("Pontuação corrigida com sucesso!")
                        }
                        .addOnFailureListener { erro ->
                            mostrarMensagem("Erro ao corrigir: ${erro.message}")
                        }
                }
                .addOnFailureListener { erro ->
                    mostrarMensagem("Erro ao consultar registro: ${erro.message}")
                }
        }

        // PARTE 3 (DELETE): Confirma e apaga apenas o registro pontuacoes/<id>.
        btnApagar.setOnClickListener {
            val id = etIdSelecionado.text.toString().trim()
            if (!idEhValido(id)) {
                mostrarMensagem("Informe um ID válido (sem . # $ [ ] /).")
                return@setOnClickListener
            }

            val refRegistro = referenciaPontuacoes.child(id)
            refRegistro.get()
                .addOnSuccessListener { snapshot ->
                    if (!snapshot.exists()) {
                        mostrarMensagem("Registro não encontrado! Nada foi apagado.")
                        return@addOnSuccessListener
                    }

                    val registro = snapshot.getValue(Pontuacao::class.java)
                    val descricao = if (registro != null) {
                        "${registro.nome} (${registro.pontos} pts)"
                    } else {
                        "ID $id"
                    }

                    AlertDialog.Builder(this)
                        .setTitle("Confirmar exclusão")
                        .setMessage("Tem certeza que deseja apagar $descricao?\n\nID: $id")
                        .setPositiveButton("Apagar") { _, _ ->
                            refRegistro.removeValue()
                                .addOnSuccessListener {
                                    limparCamposEdicao()
                                    mostrarMensagem("Registro apagado do ranking!")
                                }
                                .addOnFailureListener { erro ->
                                    mostrarMensagem("Erro ao apagar: ${erro.message}")
                                }
                        }
                        .setNegativeButton("Cancelar", null)
                        .show()
                }
                .addOnFailureListener { erro ->
                    mostrarMensagem("Erro ao consultar registro: ${erro.message}")
                }
        }
    }

    // READ: Ouve mudanças no nó "pontuacoes" e atualiza a lista automaticamente.
    private fun observarRankingEmTempoReal() {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val itensTemp = mutableListOf<Pontuacao>()
                for (filho in snapshot.children) {
                    val pontuacao = filho.getValue(Pontuacao::class.java) ?: continue
                    val idReal = filho.key ?: pontuacao.id
                    itensTemp.add(pontuacao.copy(id = idReal))
                }

                // Ordena do maior para o menor número de pontos.
                itensTemp.sortByDescending { it.pontos }

                listaRanking.clear()
                listaRanking.addAll(itensTemp)

                tvStatusRanking.text = if (listaRanking.isEmpty()) {
                    "Ranking vazio — salve uma pontuação!"
                } else {
                    "Ranking (${listaRanking.size} registros — toque para selecionar)"
                }

                adapterRanking.notifyDataSetChanged()
            }

            override fun onCancelled(error: DatabaseError) {
                mostrarMensagem("Erro ao carregar ranking: ${error.message}")
            }
        }

        rankingListener = listener
        referenciaPontuacoes.addValueEventListener(listener)
    }

    private fun atualizarTextoPontuacao() {
        tvPontuacaoAtual.text = "Pontos: $pontuacaoAtual"
    }

    private fun limparCamposEdicao() {
        etIdSelecionado.text.clear()
        etNomeEditar.text.clear()
        etPontosEditar.text.clear()
    }

    // Evita crash no Firebase caso o usuário digite caracteres proibidos em caminhos de banco.
    private fun idEhValido(id: String): Boolean {
        return id.isNotEmpty() && !id.any { it in ".#$[]/" }
    }

    private fun mostrarMensagem(texto: String) {
        Toast.makeText(this, texto, Toast.LENGTH_SHORT).show()
    }
}

