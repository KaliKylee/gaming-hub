# Gaming Hub (nome provisório)

Launcher de jogos para Android, em Kotlin, Jetpack Compose e Material 3.

## O que já existe (Fase 1: Fundação)

- App com as cinco áreas: Início, Biblioteca, Conquistas, Estatísticas e Configurações
- Tema escuro por padrão, com opção clara, do sistema e cores do papel de parede
- Banco de dados (Room) e preferências (DataStore)
- APK gerado automaticamente pelo GitHub Actions

Ainda **não** é possível adicionar jogos, classificar ports ou medir tempo de jogo.
As telas dessas funções avisam isso em vez de mostrar dados de exemplo.

## Como baixar o APK

1. Abra a aba **Actions** do repositório.
2. Toque na execução mais recente com marca verde.
3. Em **Artifacts**, baixe `gaming-hub-apk` (vem como `.zip`).
4. Extraia o zip e instale o `.apk`.

## Chave de assinatura (para atualizar sem perder dados)

O Android só atualiza um app se o APK novo tiver a mesma assinatura do anterior.
Sem uma chave fixa, cada build usa uma chave temporária.

No Termux:

```bash
pkg install openjdk-17
bash scripts/criar-chave.sh
```

O script mostra o que cadastrar em **Settings > Secrets and variables > Actions**.

## Onde fica cada coisa

| Caminho | Para que serve |
|---|---|
| `domain/` | Regras do app em Kotlin puro, com testes |
| `app/src/main/kotlin/.../data/` | Banco de dados e preferências |
| `app/src/main/kotlin/.../di/` | Ligação entre as peças (Hilt) |
| `app/src/main/kotlin/.../ui/` | Telas, tema e navegação |
| `app/src/main/res/` | Textos, ícones e cores |
| `gradle/libs.versions.toml` | Versões das bibliotecas |
| `.github/workflows/android.yml` | Receita do build no GitHub |
| `scripts/criar-chave.sh` | Cria a chave de assinatura no seu celular |

## Decisões de segurança e privacidade

- **Permissões:** nenhuma nesta fase, nem acesso à internet.
- **Backup do Android:** ligado. Se o backup do aparelho estiver ativo, os dados do app
  podem ser copiados para a sua conta Google. Para desligar, troque `android:allowBackup`
  para `false` no `AndroidManifest.xml`.
- **Repositório público:** qualquer pessoa pode ler o código, e usuários logados no
  GitHub podem baixar os APKs gerados pelo Actions.
- **Chave de assinatura:** nunca envie `release.jks`, `release.base64` ou a senha para o
  repositório nem em conversas. Os GitHub Secrets não aparecem no repositório, mas quem
  puder alterar o workflow (quem tem permissão de escrita) consegue extraí-los.
