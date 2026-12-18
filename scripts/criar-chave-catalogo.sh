#!/usr/bin/env bash
# Cria o par de chaves que assina o catálogo de ports do Gaming Hub, no SEU celular (Termux).
#
#  - catalogo-privada.pem  -> SECRETA. Fica só aqui, protegida por senha. Nunca vai para o
#                             GitHub, para o chat ou para qualquer outro lugar.
#  - catalogo-publica.pem  -> pública. É a que vai para dentro do app (e pode ser compartilhada).
#
# Nada daqui é enviado para a internet.
set -euo pipefail
umask 077

command -v openssl >/dev/null || { echo "Instale antes: pkg install openssl-tool"; exit 1; }

dir="${1:-$HOME/gaming-hub-chave}"
mkdir -p "$dir"
privada="$dir/catalogo-privada.pem"
publica="$dir/catalogo-publica.pem"

if [ -e "$privada" ]; then
  echo "Já existe uma chave do catálogo em $dir. Não vou sobrescrever."
  exit 1
fi

read -rsp "Crie uma senha para a chave do catálogo (mínimo 8 caracteres): " senha; echo
read -rsp "Repita a senha: " repetida; echo
[ "$senha" = "$repetida" ] || { echo "As senhas não conferem."; exit 1; }
[ "${#senha}" -ge 8 ] || { echo "Senha curta demais."; exit 1; }

# A senha vai por variável de ambiente para não aparecer na lista de processos.
export SENHA_CATALOGO="$senha"
openssl genpkey -algorithm EC -pkeyopt ec_paramgen_curve:P-256 \
  -aes-256-cbc -pass env:SENHA_CATALOGO -out "$privada"
openssl pkey -in "$privada" -passin env:SENHA_CATALOGO -pubout -out "$publica"
chmod 600 "$privada"
unset SENHA_CATALOGO

cat <<MSG

Pronto. Arquivos criados em: $dir

  SECRETA (não mostre a ninguém): $privada
  Pública (pode compartilhar):     $publica

Guarde uma cópia da chave secreta e da senha em um lugar seguro, fora do celular.
Se você perder qualquer uma das duas, não dá mais para publicar atualizações do catálogo
para os apps já instalados (seria preciso lançar um app novo com outra chave).

Agora, para o app passar a aceitar atualizações assinadas, a chave PÚBLICA precisa entrar no app.
Mostre-a com:

  cat "$publica"

e cole aqui no chat (ela começa com -----BEGIN PUBLIC KEY-----). Só a pública!
NUNCA envie o arquivo catalogo-privada.pem nem a senha.
MSG
