# Catálogo de ports

O Gaming Hub só marca um jogo como **PORT OFICIAL** ou **PORT NÃO OFICIAL** quando o app
instalado bate com uma entrada do catálogo em **dois** pontos:

1. o nome do pacote (`packageName`), e
2. o certificado que assinou o app (`certificateSha256`).

O nome do pacote sozinho nunca basta, porque qualquer pessoa pode copiá-lo. O certificado só
pode ser reproduzido por quem tem a chave privada do desenvolvedor.

Se o pacote consta no catálogo mas o certificado é outro, o jogo fica **NÃO VERIFICADO** e a
janela "Por que este selo?" mostra um aviso.

## Onde fica

`app/src/main/assets/catalog/catalog.json`. Ele vai dentro do APK (protegido pela assinatura do
app) e só muda quando sai uma nova versão. O app não usa internet para isso.

## Como incluir um jogo

1. No app, abra o jogo, toque em **Por que este selo?** e use **Copiar modelo para o catálogo**.
2. Cole o modelo dentro da lista `entries` do `catalog.json`.
3. Troque o texto de `classification` por `OFFICIAL_PORT` ou `UNOFFICIAL_PORT`.
4. Preencha `developer` e, principalmente, `sourceUrl` (link `https://` onde dá para conferir).
   **Port oficial exige `sourceUrl`.**
5. Salve (commit). O GitHub Actions gera um novo APK; instale por cima.

Exemplo de uma entrada:

```json
{
  "schemaVersion": 1,
  "entries": [
    {
      "id": "com.exemplo.jogo",
      "gameName": "Nome do jogo",
      "packageName": "com.exemplo.jogo",
      "certificateSha256": ["AA:BB:..."],
      "classification": "UNOFFICIAL_PORT",
      "developer": "Quem fez o port",
      "sourceUrl": "https://exemplo.com/pagina-do-port",
      "notes": ""
    }
  ]
}
```

## Regras

- `classification` aceita só `OFFICIAL_PORT` ou `UNOFFICIAL_PORT`.
- Um app com mais de um assinante precisa ter todos os certificados na entrada.
- Entradas com erro são ignoradas e listadas em **Ajustes > Catálogo de ports**.
- Dois `id` iguais, ou o mesmo pacote com certificado em comum, contam como conflito: vale a primeira.
- Quem decide se um port é oficial é quem cuida do catálogo, com a fonte indicada. O app apenas
  confere que o app instalado é o mesmo que foi catalogado.
