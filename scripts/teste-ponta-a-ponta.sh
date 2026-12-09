#!/usr/bin/env bash
# verificacao ponta a ponta do multaja contra o gateway, com os containers ja em execucao
set -u

cd "$(dirname "$0")/.."

BASE="${GATEWAY_URL:-http://localhost:8080}/api"
ARQUIVO_RESPOSTA="$(mktemp)"
ARQUIVO_CORPO="$(mktemp)"
trap 'rm -f "$ARQUIVO_RESPOSTA" "$ARQUIVO_CORPO"' EXIT

TOTAL=0
FALHAS=0
STATUS=""
CORPO=""

verificar() {
  TOTAL=$((TOTAL + 1))
  if [ "$2" = "ok" ]; then
    echo "[OK]      $1"
  else
    FALHAS=$((FALHAS + 1))
    echo "[FALHOU]  $1"
    echo "          status HTTP: $STATUS | resposta: ${CORPO:0:300}"
  fi
}

condicao() {
  if "$@"; then echo ok; else echo falhou; fi
}

requisitar() {
  local metodo="$1" caminho="$2" token="${3:-}" corpo="${4:-}"
  local argumentos=(-s -o "$ARQUIVO_RESPOSTA" -w '%{http_code}' -X "$metodo" "$BASE$caminho"
    -H 'Content-Type: application/json')
  [ -n "$token" ] && argumentos+=(-H "Authorization: Bearer $token")
  if [ -n "$corpo" ]; then
    # o corpo vai por arquivo para preservar o utf-8 em qualquer terminal
    printf '%s' "$corpo" > "$ARQUIVO_CORPO"
    argumentos+=(--data-binary "@$ARQUIVO_CORPO")
  fi
  STATUS="$(curl "${argumentos[@]}")"
  CORPO="$(cat "$ARQUIVO_RESPOSTA")"
}

campo() {
  printf '%s' "$1" | grep -o "\"$2\":\"\{0,1\}[^,\"}]*" | head -n 1 | sed -E "s/\"$2\":\"?//"
}

objetos() {
  printf '%s' "$1" | sed 's/},{/}\n{/g'
}

objeto_com() {
  objetos "$1" | grep -F -- "$2" | head -n 1
}

contem() {
  printf '%s' "$1" | grep -qF -- "$2"
}

aguardar_servicos() {
  echo "Aguardando os serviços ficarem disponíveis no gateway..."
  local limite=$((SECONDS + 240))
  while [ $SECONDS -lt $limite ]; do
    requisitar POST /auth/login "" '{"email":"admin@multaja.com","senha":"Admin@123"}'
    if [ "$STATUS" = "200" ]; then
      local token
      token="$(campo "$CORPO" token)"
      requisitar GET /notificacoes "$token"
      local s1="$STATUS"
      requisitar GET /contestacoes/notificacao/999999 "$token"
      if [ "$s1" = "200" ] && [ "$STATUS" = "404" ]; then
        echo "Serviços disponíveis."
        return 0
      fi
    fi
    sleep 3
  done
  echo "Os serviços não ficaram disponíveis a tempo."
  exit 1
}

aguardar_notificacoes() {
  local token="$1" id="$2"
  local limite=$((SECONDS + 180))
  while [ $SECONDS -lt $limite ]; do
    requisitar GET "/notificacoes/$id" "$token"
    [ "$STATUS" = "200" ] && return 0
    sleep 3
  done
  return 1
}

hoje="$(date +%Y-%m-%d)"

aguardar_servicos
echo
echo "== Autenticação =="

requisitar POST /auth/login "" '{"email":"admin@multaja.com","senha":"Admin@123"}'
TOKEN_ADMIN="$(campo "$CORPO" token)"
verificar "Login válido do administrador retorna token" \
  "$(condicao test "$STATUS" = 200 -a -n "$TOKEN_ADMIN")"

requisitar POST /auth/login "" '{"email":"anabeatriz@multaja.com","senha":"Prop@123"}'
TOKEN_ANA="$(campo "$CORPO" token)"
verificar "Login válido da proprietária Ana Beatriz retorna token e perfil PROPRIETARIO" \
  "$(condicao test "$STATUS" = 200 -a -n "$TOKEN_ANA" -a "$(campo "$CORPO" perfil)" = PROPRIETARIO)"

requisitar POST /auth/login "" '{"email":"admin@multaja.com","senha":"senha-errada"}'
verificar "Login com senha inválida retorna 401" "$(condicao test "$STATUS" = 401)"

requisitar GET /notificacoes
verificar "Requisição sem token retorna 401" "$(condicao test "$STATUS" = 401)"

requisitar GET /notificacoes "token.invalido.qualquer"
verificar "Requisição com token inválido retorna 401" "$(condicao test "$STATUS" = 401)"

echo
echo "== Unidades e rotas internas =="

requisitar GET /unidades "$TOKEN_ADMIN"
UNIDADES="$CORPO"
UNIDADE_A101="$(campo "$(objeto_com "$UNIDADES" 'Apto 101')" id)"
UNIDADE_A102="$(campo "$(objeto_com "$UNIDADES" 'Apto 102')" id)"
UNIDADE_B201="$(campo "$(objeto_com "$UNIDADES" 'Apto 201')" id)"
verificar "Administrador lista as unidades do seed" \
  "$(condicao test "$STATUS" = 200 -a -n "$UNIDADE_A101" -a -n "$UNIDADE_A102" -a -n "$UNIDADE_B201")"

requisitar GET /unidades "$TOKEN_ANA"
verificar "Proprietária não pode listar unidades (403)" "$(condicao test "$STATUS" = 403)"

requisitar GET "/unidades/$UNIDADE_A101" "$TOKEN_ADMIN"
verificar "Rota interna GET /unidades/{id} bloqueada no gateway" "$(condicao test "$STATUS" = 404)"

requisitar PATCH "/notificacoes/1/status" "$TOKEN_ADMIN" '{"status":"ENCERRADA"}'
verificar "Rota interna PATCH /notificacoes/{id}/status bloqueada no gateway" "$(condicao test "$STATUS" = 404)"

echo
echo "== Notificações =="

NOVA="{\"unidadeId\":$UNIDADE_A101,\"tipoInfracao\":\"BARULHO\",\"descricao\":\"Música alta durante a madrugada (teste ponta a ponta).\",\"dataOcorrencia\":\"$hoje\"}"

requisitar POST /notificacoes "$TOKEN_ANA" "$NOVA"
verificar "Proprietária tentando criar notificação recebe 403" "$(condicao test "$STATUS" = 403)"

requisitar POST /notificacoes "$TOKEN_ADMIN" "$NOVA"
N1="$(campo "$CORPO" id)"
verificar "Administrador cria notificação com status Pendente" \
  "$(condicao test "$STATUS" = 201 -a "$(campo "$CORPO" status)" = PENDENTE -a "$(campo "$CORPO" proprietarioId)" != "")"

requisitar POST /notificacoes "$TOKEN_ADMIN" "{\"unidadeId\":$UNIDADE_A101,\"tipoInfracao\":\"LIXO\",\"descricao\":\"\",\"dataOcorrencia\":\"$hoje\"}"
verificar "Criação sem descrição é recusada com 400" "$(condicao test "$STATUS" = 400)"

requisitar GET "/notificacoes?unidadeId=$UNIDADE_A101&status=PENDENTE" "$TOKEN_ADMIN"
FILTRADAS="$CORPO"
TOTAL_FILTRADAS="$(objetos "$FILTRADAS" | grep -c '"id"')"
CORRESPONDENTES="$(objetos "$FILTRADAS" | grep "\"unidadeId\":$UNIDADE_A101," | grep -c '"status":"PENDENTE"')"
verificar "Listagem filtrada por unidade e status traz apenas itens correspondentes" \
  "$(condicao test "$STATUS" = 200 -a "$TOTAL_FILTRADAS" -gt 0 -a "$TOTAL_FILTRADAS" = "$CORRESPONDENTES")"
verificar "Listagem filtrada contém a notificação recém-criada" "$(condicao contem "$FILTRADAS" "\"id\":$N1,")"

requisitar GET "/notificacoes?status=ENCERRADA" "$TOKEN_ADMIN"
verificar "Filtro por status Encerrada não traz a notificação pendente" \
  "$(condicao test "$STATUS" = 200 -a -z "$(objetos "$CORPO" | grep "\"id\":$N1,")")"

requisitar GET /notificacoes "$TOKEN_ANA"
LISTA_ANA="$CORPO"
DE_OUTROS="$(objetos "$LISTA_ANA" | grep '"id"' | grep -v "\"unidadeId\":$UNIDADE_A101," | grep -vc "\"unidadeId\":$UNIDADE_A102,")"
verificar "Proprietária vê apenas notificações das suas unidades" \
  "$(condicao test "$STATUS" = 200 -a "$DE_OUTROS" = 0 -a -n "$(objetos "$LISTA_ANA" | grep "\"id\":$N1,")")"

requisitar GET "/notificacoes?unidadeId=$UNIDADE_B201" "$TOKEN_ADMIN"
NOTIF_BRUNO="$(campo "$CORPO" id)"
requisitar GET "/notificacoes/$NOTIF_BRUNO" "$TOKEN_ANA"
verificar "Proprietária acessando notificação de outra unidade recebe 403 ou 404" \
  "$(condicao test -n "$NOTIF_BRUNO" -a \( "$STATUS" = 403 -o "$STATUS" = 404 \))"

echo
echo "== Contestações =="

requisitar POST /contestacoes "$TOKEN_ANA" "{\"notificacaoId\":$N1,\"texto\":\"Não houve barulho nesse horário.\"}"
C1="$(campo "$CORPO" id)"
verificar "Contestação válida fica Aguardando análise" \
  "$(condicao test "$STATUS" = 201 -a "$(campo "$CORPO" status)" = AGUARDANDO_ANALISE)"

requisitar GET "/notificacoes/$N1" "$TOKEN_ANA"
verificar "Notificação contestada passa para Contestada com contestação aberta" \
  "$(condicao test "$(campo "$CORPO" status)" = CONTESTADA -a "$(campo "$CORPO" contestacaoAberta)" = true)"

requisitar POST /contestacoes "$TOKEN_ANA" "{\"notificacaoId\":$N1,\"texto\":\"Segunda tentativa.\"}"
verificar "Segunda contestação da mesma notificação é recusada (409/422)" \
  "$(condicao test "$STATUS" = 409 -o "$STATUS" = 422)"

requisitar GET /notificacoes "$TOKEN_ADMIN"
EXPIRADA="$(campo "$(objeto_com "$CORPO" 'latindo')" id)"
requisitar POST /contestacoes "$TOKEN_ANA" "{\"notificacaoId\":$EXPIRADA,\"texto\":\"Contestação fora do prazo.\"}"
verificar "Contestação com prazo expirado é recusada (422)" \
  "$(condicao test -n "$EXPIRADA" -a "$STATUS" = 422)"

requisitar POST /contestacoes "$TOKEN_ADMIN" "{\"notificacaoId\":$N1,\"texto\":\"Admin não contesta.\"}"
verificar "Administrador não pode criar contestação (403)" "$(condicao test "$STATUS" = 403)"

requisitar GET "/contestacoes/notificacao/$N1" "$TOKEN_ADMIN"
verificar "Administrador vê a contestação no detalhe da notificação" \
  "$({ test "$STATUS" = 200 -a "$(campo "$CORPO" id)" = "$C1" -a -n "$(campo "$CORPO" dataEnvio)" && contem "$CORPO" 'Não houve barulho'; } && echo ok || echo falhou)"

requisitar PUT "/contestacoes/$C1/resposta" "$TOKEN_ADMIN" '{"decisao":"REJEITAR","justificativa":"  "}'
verificar "Rejeitar sem justificativa retorna erro 400" "$(condicao test "$STATUS" = 400)"

requisitar PUT "/contestacoes/$C1/resposta" "$TOKEN_ANA" '{"decisao":"ACEITAR"}'
verificar "Proprietária não pode responder contestação (403)" "$(condicao test "$STATUS" = 403)"

requisitar PUT "/contestacoes/$C1/resposta" "$TOKEN_ADMIN" '{"decisao":"ACEITAR"}'
verificar "Aceitar deixa a contestação Aceita" "$(condicao test "$STATUS" = 200 -a "$(campo "$CORPO" status)" = ACEITA)"
requisitar GET "/notificacoes/$N1" "$TOKEN_ADMIN"
verificar "Após aceitar, a notificação fica Encerrada" "$(condicao test "$(campo "$CORPO" status)" = ENCERRADA)"

requisitar PUT "/contestacoes/$C1/resposta" "$TOKEN_ADMIN" '{"decisao":"REJEITAR","justificativa":"Tarde demais."}'
verificar "Responder contestação já analisada é recusado (409)" "$(condicao test "$STATUS" = 409)"

requisitar POST /notificacoes "$TOKEN_ADMIN" "{\"unidadeId\":$UNIDADE_A102,\"tipoInfracao\":\"OUTRO\",\"descricao\":\"Vaga de garagem ocupada indevidamente (teste ponta a ponta).\",\"dataOcorrencia\":\"$hoje\"}"
N2="$(campo "$CORPO" id)"
requisitar POST /contestacoes "$TOKEN_ANA" "{\"notificacaoId\":$N2,\"texto\":\"A vaga estava liberada pelo condomínio.\"}"
C2="$(campo "$CORPO" id)"
requisitar PUT "/contestacoes/$C2/resposta" "$TOKEN_ADMIN" '{"decisao":"REJEITAR","justificativa":"Não há registro de liberação da vaga."}'
verificar "Rejeitar com justificativa deixa a contestação Rejeitada" \
  "$(condicao test "$STATUS" = 200 -a "$(campo "$CORPO" status)" = REJEITADA)"
requisitar GET "/notificacoes/$N2" "$TOKEN_ADMIN"
verificar "Após rejeitar, a notificação fica Encerrada" "$(condicao test "$(campo "$CORPO" status)" = ENCERRADA)"

requisitar GET "/contestacoes/notificacao/$N2" "$TOKEN_ANA"
verificar "Proprietária vê o resultado e a justificativa do administrador" \
  "$({ test "$STATUS" = 200 -a "$(campo "$CORPO" status)" = REJEITADA && contem "$CORPO" 'Não há registro de liberação da vaga.'; } && echo ok || echo falhou)"

requisitar POST /auth/login "" '{"email":"diego@multaja.com","senha":"Prop@123"}'
TOKEN_DIEGO="$(campo "$CORPO" token)"
requisitar GET "/contestacoes/notificacao/$N2" "$TOKEN_DIEGO"
verificar "Outro proprietário não acessa a contestação (403)" "$(condicao test "$STATUS" = 403)"

echo
echo "== Circuit breaker =="

requisitar POST /notificacoes "$TOKEN_ADMIN" "{\"unidadeId\":$UNIDADE_A101,\"tipoInfracao\":\"ANIMAIS\",\"descricao\":\"Animal solto na área comum (teste ponta a ponta).\",\"dataOcorrencia\":\"$hoje\"}"
N3="$(campo "$CORPO" id)"

echo "Parando o notificacao-service..."
docker compose stop notificacao-service >/dev/null 2>&1

requisitar POST /contestacoes "$TOKEN_ANA" "{\"notificacaoId\":$N3,\"texto\":\"Contestação com serviço fora do ar.\"}"
verificar "Com o notificacao-service parado, contestar retorna 503 com a mensagem do fallback" \
  "$({ test "$STATUS" = 503 && contem "$CORPO" 'Serviço temporariamente indisponível. Tente novamente em instantes.'; } && echo ok || echo falhou)"

echo "Religando o notificacao-service..."
docker compose start notificacao-service >/dev/null 2>&1
if aguardar_notificacoes "$TOKEN_ADMIN" "$N3"; then
  verificar "O notificacao-service voltou a responder pelo gateway" ok
else
  verificar "O notificacao-service voltou a responder pelo gateway" falhou
fi

echo
echo "Resultado: $((TOTAL - FALHAS)) de $TOTAL verificações passaram."
if [ "$FALHAS" -gt 0 ]; then
  echo "Existem $FALHAS verificações com falha."
  exit 1
fi
echo "Todas as verificações passaram."
