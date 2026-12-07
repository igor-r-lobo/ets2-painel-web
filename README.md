# ets2-painel-web

Painel de instrumentos do caminhão no celular/tablet para **Euro Truck Simulator 2** e **American Truck Simulator**, com **botões que acionam o jogo no PC** (freio de mão, pisca-alerta, limpador, carreta, Start/Stop e OK).

Junta em um único programa:

- o **ETS2 Telemetry Server 4.0** (C#/.NET, de Funbit), reescrito em **Java 21**;
- o **FH6 Teclas** (ponte HTTP → teclado), que antes era um programa separado na porta 25556.

Tudo funciona em **uma porta só (25555)** e as skins usam **WebSocket** em vez de SignalR.

## Usando (versão pronta)

1. Abra `ets2-painel-web.exe` (não precisa instalar Java, ele já vem junto).
2. Na primeira vez o programa:
   - instala o plugin de telemetria no ETS2 e no ATS (procura nas bibliotecas da Steam; se não achar, pergunta a pasta — *Cancelar* pula um jogo que você não tem);
   - pede permissão para liberar a porta 25555 no Firewall do Windows (só rede local).
3. A janela mostra o endereço do painel, ex.: `http://192.168.0.10:25555/`. Abra no navegador do celular/tablet (mesma rede Wi-Fi) e escolha a skin.
4. Abra o jogo. Os botões só funcionam com o **jogo em primeiro plano** no PC.

Fechar a janela encerra o servidor; minimizar manda para a bandeja do Windows.

### Opções de linha de comando

| Opção | Efeito |
|---|---|
| `-uninstall` | remove o plugin dos jogos e a regra de firewall |
| `--sem-janela` | roda só no console (sem janela, sem assistente) |
| `--porta=25560` | usa outra porta (ex.: para comparar com o servidor antigo) |
| `--dados-teste` | usa `Ets2TestTelemetry.json` em vez do jogo (para criar/testar skins) |
| `--qualquer-janela` | envia teclas para qualquer janela ativa (**só para testes**) |

## Configuração

- `config/app.properties` — porta, dados de teste (`UseTestTelemetry`), regras dos botões e broadcast HTTP.
- `config/keys.json` — ação → tecla (scancode). Mude aqui se alterou os controles no jogo. **Só as ações listadas são aceitas.**

| Ação | Tecla padrão |
|---|---|
| `parkbrake` | Espaço |
| `hazard` | F |
| `wiperup` / `wiperdown` | P / C |
| `trailer` | T |
| `startstop` (toque) / `engine` (segurar) | Q / E |
| `ok` | Enter |

Segurança dos botões (igual ao FH6 Teclas): lista branca de ações, só pedidos da rede local (127.x, 10.x, 172.16–31.x, 192.168.x) e só com ETS2/ATS em primeiro plano.

## API

| Rota | Descrição |
|---|---|
| `GET /` | menu de skins |
| `GET /config.json` | lista de skins |
| `GET\|POST /api/ets2/telemetry` | JSON da telemetria (mesmo formato do servidor original, ver `Telemetry.md` do projeto original) |
| `WS /api/ws` | envie o texto `r`, recebe o JSON; repita para o próximo quadro |
| `GET /api/keys/ping` | `{"ok":true,"jogoEmFoco":true}` |
| `GET /api/keys/{acao}` | aperta a tecla. 200 ok · 403 fora da rede local · 404 ação desconhecida · 409 jogo sem foco |

Diferença em relação ao original: em `trailer2..trailer10`, `placement` agora traz a posição de cada carreta (o original repetia a da primeira).

## Compilando

Requisitos: **JDK 21** (Temurin recomendado). O Maven vem pelo wrapper (`mvnw.cmd`).

```
build.bat
```

Gera `dist\ets2-painel-web\` com `ets2-painel-web.exe`, Java embutido, `html\`, `config\` e `plugins\`.

Só compilar e testar: `mvnw.cmd test`. Rodar sem empacotar: `mvnw.cmd package` e depois `java -jar target\ets2-painel-web.jar` (na pasta do projeto).

### Estrutura

```
src/main/java/ets2painelweb/
  App.java                 ponto de entrada
  config/                  app.properties e settings.json
  telemetry/               memória compartilhada (JNA), layout, conversão para JSON
  keys/                    botões: lista branca, rede local, SendInput
  web/                     servidor HTTP/WebSocket (Javalin)
  setup/                   plugin, Steam, firewall (UAC)
  broadcast/               POST periódico opcional
  ui/                      janela Swing e bandeja
src/main/resources/telemetry-layout.json   offsets da struct (gerado)
html/                      menu e skins (JS)
tools/layout-gen/          gera o telemetry-layout.json a partir da struct C# original
tools/compare-json.ps1     compara o JSON do servidor antigo com o novo
plugins/                   plugin de telemetria do jogo (DLL)
```

### Layout da memória compartilhada

O plugin do jogo grava uma struct de 21520 bytes em `Local\SimTelemetrySCS`. Os offsets em `telemetry-layout.json` são gerados pelo próprio .NET a partir da struct original (`tools/layout-gen/gerar.bat`, usa o `csc.exe` que vem no Windows), garantindo leitura idêntica à do servidor C#.

### Criando uma skin

Copie `html/skins/template`, renomeie a pasta e o `name` em `config.json`, e edite `dashboard.js` (`build` desenha o SVG, `render` atualiza a cada quadro). O kit comum (`html/scripts/cluster-kit.js`) traz ícones, layout responsivo e a barra de botões.

## Licença

GPL-3.0 (herdada do ETS2 Telemetry Server original). Veja `LICENSE`.
