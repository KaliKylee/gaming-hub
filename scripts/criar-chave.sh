#!/usr/bin/env bash
# Cria a chave de assinatura do Gaming Hub no SEU celular (Termux).
# A chave e a senha não são enviadas para lugar nenhum por este script.
set -euo pipefail
umask 077

command -v keytool >/dev/null || { echo "Instale antes: pkg install openjdk-17"; exit 1; }

dir="${1:-$HOME/gaming-hub-chave}"
mkdir -p "$dir"
if [ -e "$dir/release.jks" ]; then
  echo "Já existe uma chave em $dir. Não vou sobrescrever."
  exit 1
fi

read -rsp "Crie uma senha (mínimo 8 caracteres): " senha; echo
read -rsp "Repita a senha: " repetida; echo
[ "$senha" = "$repetida" ] || { echo "As senhas não conferem."; exit 1; }
[ "${#senha}" -ge 8 ] || { echo "Senha curta demais."; exit 1; }

# A senha vai por variável de ambiente para não aparecer na lista de processos.
SENHA_CHAVE="$senha" keytool -genkeypair \
  -keystore "$dir/release.jks" -storetype PKCS12 \
  -alias gaminghub -keyalg RSA -keysize 2048 -validity 10000 \
  -dname "CN=Gaming Hub" \
  -storepass:env SENHA_CHAVE -keypass:env SENHA_CHAVE

base64 -w0 "$dir/release.jks" > "$dir/release.base64"

cat <<EOF

Chave criada em: $dir

Guarde uma cópia de release.jks e da senha em um lugar seguro, fora do celular.
Se você perder qualquer um dos dois, não dá para atualizar o app já instalado.

No GitHub: Settings > Secrets and variables > Actions > New repository secret
  KEYSTORE_BASE64    conteúdo do arquivo release.base64
  KEYSTORE_PASSWORD  a senha que você criou
  KEY_ALIAS          gaminghub
  KEY_PASSWORD       a mesma senha

Para ver o conteúdo a copiar:  cat "$dir/release.base64"
EOF
