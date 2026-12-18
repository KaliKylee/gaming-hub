#!/usr/bin/env bash
# Assina o catálogo de ports do Gaming Hub (rode na raiz do repositório clonado, no Termux).
#
# O que faz:
#   1. aumenta o "catalogVersion" em 1 (a versão só pode subir; é isso que impede que uma cópia
#      antiga do catálogo seja usada no lugar de uma nova);
#   2. assina app/src/main/assets/catalog/catalog.json com a sua chave secreta;
#   3. confere a assinatura e confirma que a chave é a mesma que está dentro do app.
# Depois é só fazer commit e push dos dois arquivos.
set -euo pipefail
umask 077

command -v openssl >/dev/null || { echo "Instale antes: pkg install openssl-tool"; exit 1; }

privada="${1:-$HOME/gaming-hub-chave/catalogo-privada.pem}"
pasta="app/src/main/assets/catalog"
catalogo="$pasta/catalog.json"
assinatura="$pasta/catalog.json.sig"
publica_app="$pasta/catalog-public-key.pem"

[ -f "$privada" ] || { echo "Não achei a chave secreta em $privada (rode scripts/criar-chave-catalogo.sh antes)."; exit 1; }
[ -f "$catalogo" ] || { echo "Não achei $catalogo. Rode este script na raiz do repositório."; exit 1; }
[ -f "$publica_app" ] || { echo "Não achei $publica_app. A chave pública do catálogo precisa estar no repositório."; exit 1; }

padrao='"catalogVersion"[[:space:]]*:[[:space:]]*[0-9]+'
grep -Eq "$padrao" "$catalogo" || { echo "O catalog.json precisa ter a linha \"catalogVersion\": NUMERO."; exit 1; }
atual="$(grep -Eo "$padrao" "$catalogo" | grep -Eo '[0-9]+$' | head -n1)"
nova=$((atual + 1))

read -rp "Vai publicar o catálogo na versão $nova (a atual é $atual). Continuar? [s/N] " resposta
case "$resposta" in s|S|sim|SIM) ;; *) echo "Cancelado."; exit 1;; esac

read -rsp "Senha da chave do catálogo: " senha; echo
export SENHA_CATALOGO="$senha"

tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"; unset SENHA_CATALOGO' EXIT

# Tudo é feito em uma cópia; os arquivos do repositório só mudam se der tudo certo.
sed -E "s/(\"catalogVersion\"[[:space:]]*:[[:space:]]*)[0-9]+/\1$nova/" "$catalogo" > "$tmp/catalog.json"

openssl dgst -sha256 -sign "$privada" -passin env:SENHA_CATALOGO -out "$tmp/sig.bin" "$tmp/catalog.json" \
  || { echo "Não consegui assinar (senha errada?)."; exit 1; }

openssl pkey -in "$privada" -passin env:SENHA_CATALOGO -pubout -out "$tmp/publica.pem"
# Compara a chave pública derivada da sua chave secreta com a que está dentro do app.
hash_app="$(openssl pkey -pubin -in "$publica_app" -outform DER | sha256sum | cut -d' ' -f1)"
hash_sua="$(openssl pkey -pubin -in "$tmp/publica.pem" -outform DER | sha256sum | cut -d' ' -f1)"
[ "$hash_app" = "$hash_sua" ] || {
  echo "ATENÇÃO: esta chave secreta NÃO é a do app (a chave pública do repositório é outra)."
  echo "Os apps iam recusar este catálogo. Nada foi alterado."
  exit 1
}

openssl dgst -sha256 -verify "$tmp/publica.pem" -signature "$tmp/sig.bin" "$tmp/catalog.json" >/dev/null \
  || { echo "A conferência da assinatura falhou. Nada foi alterado."; exit 1; }

cp "$tmp/catalog.json" "$catalogo"
base64 -w0 "$tmp/sig.bin" > "$assinatura"

cat <<MSG

Catálogo assinado: versão $nova.
Arquivos para enviar ao GitHub:
  $catalogo
  $assinatura

  git add $catalogo $assinatura
  git commit -m "Catálogo versão $nova"
  git push

Depois do push, no app: Ajustes > Catálogo de ports > Atualizar catálogo agora.
(O GitHub pode levar alguns minutos para servir os arquivos novos.)
MSG
