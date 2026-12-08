# Jogo de Ranking (Android + Firebase)

Aplicativo Android desenvolvido em Kotlin com CRUD completo integrado ao **Firebase Realtime Database**.

## Funcionalidades

- **Pontuação da rodada atual (`+1` e `-1`):** altera a pontuação local na memória do aparelho, com trava para nunca permitir valores negativos.
- **Create (`Salvar`):** grava o nome do jogador e a pontuação no Firebase gerando um identificador único (`push().key`) em `pontuacoes/<id>`.
- **Read (`Ranking`):** lê e atualiza a lista em tempo real ordenada da maior para a menor pontuação.
- **Update (`Corrigir`):** seleciona um item da lista (ou informa o ID), valida se o registro existe e atualiza nome e/ou pontos via `updateChildren` sem criar registros duplicados.
- **Delete (`Apagar`):** valida se o registro existe, exibe diálogo de confirmação (`AlertDialog`) e remove apenas o nó `pontuacoes/<id>` via `removeValue`.

## Tecnologias

- **Linguagem:** Kotlin
- **Interface:** Android SDK (XML Views + Material 3)
- **Banco de Dados:** Firebase Realtime Database

## Como executar

1. Crie um projeto no [Firebase Console](https://console.firebase.google.com) com o **Realtime Database** ativado.
2. Registre um aplicativo Android com o nome de pacote `com.renan.jogoranking`.
3. Baixe o arquivo `google-services.json` e salve em `app/google-services.json`.
4. Abra a pasta do projeto no **Android Studio**, aguarde o *Gradle Sync* e execute em um celular ou emulador.
