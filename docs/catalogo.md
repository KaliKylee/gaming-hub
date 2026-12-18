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

`app/src/main/assets/catalog/catalog.json`. Uma cópia vai dentro do APK (protegida pela assinatura
do app). O app também pode baixar uma versão **mais nova**, assinada por você, sem precisar de um
app novo (veja "Atualizar sem lançar um app novo" mais abaixo).

## Como incluir um jogo

1. No app, abra o jogo, toque em **Por que este selo?** e use **Copiar modelo para o catálogo**.
2. Cole o modelo dentro da lista `entries` do `catalog.json`.
3. Troque o texto de `classification` por `OFFICIAL_PORT` ou `UNOFFICIAL_PORT`.
4. Preencha `developer` e, principalmente, `sourceUrl` (link `https://` onde dá para conferir).
   **Port oficial exige `sourceUrl`.**
5. Salve (commit). O GitHub Actions gera um novo APK; instale por cima.
   (Para chegar nos apps já instalados sem um APK novo, assine e publique: veja a seção abaixo.)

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

## Atualizar sem lançar um app novo

O catálogo pode ser baixado pela internet, mas **só é aceito se estiver assinado** com a sua chave
secreta. A chave pública correspondente fica dentro do app. Assim, mesmo que alguém consiga trocar
o arquivo no GitHub (ou interceptar a conexão), o app recusa o que não tiver a sua assinatura.

### Uma vez só: criar a chave (no Termux)

1. `pkg install openssl-tool`
2. Na pasta do repositório clonado: `bash scripts/criar-chave-catalogo.sh`
3. Escolha uma senha. Os arquivos ficam em `~/gaming-hub-chave/`:
   - `catalogo-privada.pem`: **secreta**. Nunca envie a ninguém, nem coloque no GitHub.
   - `catalogo-publica.pem`: pública.
4. Guarde uma cópia da chave secreta e da senha fora do celular.
5. A chave **pública** precisa entrar no app: salve o conteúdo dela em
   `app/src/main/assets/catalog/catalog-public-key.pem`, faça commit e instale o APK novo.
   Sem esse arquivo, o botão de atualizar fica desativado.

### Toda vez que mudar o catálogo

1. Edite `app/src/main/assets/catalog/catalog.json` (veja "Como incluir um jogo").
2. `bash scripts/assinar-catalogo.sh` — aumenta o `catalogVersion` em 1, assina e confere.
3. `git add app/src/main/assets/catalog && git commit -m "Catálogo" && git push`
4. No app: **Ajustes > Catálogo de ports > Atualizar catálogo agora**.

Editar o `catalog.json` direto pelo GitHub (sem rodar o script) deixa a assinatura velha: os apps
**recusam** a atualização até você assinar de novo. É seguro, só não chega nos aparelhos.

### Como o app se protege

- A assinatura (ECDSA P-256 com SHA-256) é conferida **antes** de o conteúdo ser lido.
- O `catalogVersion` só pode subir: uma cópia antiga, mesmo assinada de verdade, é recusada.
- O catálogo baixado fica guardado no app e a assinatura é conferida de novo a cada uso.
- Só vale o de maior versão entre o que vem no APK e o baixado.
- Só HTTPS, com limite de tamanho e tempo; nada da sua biblioteca é enviado.
- O endereço fica em `CATALOG_BASE_URL` (`app/build.gradle.kts`) e aponta para o arquivo no GitHub
  (o repositório precisa estar **público** para esse endereço funcionar sem login).
- "Atualizar sozinho" fica **desligado por padrão**; quando ligado, confere no máximo 1 vez por dia.

### Se a chave for perdida ou vazar

- Perdida: não dá mais para publicar atualizações aceitas pelos apps instalados. É preciso lançar um
  app novo com uma chave pública nova.
- Vazada: quem tiver a chave **e** conseguir publicar no endereço do catálogo poderia marcar jogos
  como oficiais. Troque a chave, lance um app novo com a pública nova e os apps antigos deixam de
  aceitar o catálogo (ficam com o que veio no APK).
