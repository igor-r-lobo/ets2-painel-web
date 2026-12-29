# ets2-painel-web

[![English](https://img.shields.io/badge/lang-English-blue.svg)](README.md)
[![Português (BR)](https://img.shields.io/badge/lang-Portugu%C3%AAs%20(BR)-green.svg)](README.pt-BR.md)

Painel de instrumentos do caminhão no **celular ou tablet** para **Euro Truck Simulator 2 (ETS2)** e **American Truck Simulator (ATS)**, com **botões físicos virtuais** que acionam o jogo no PC: freio de mão, pisca-alerta, limpador de para-brisa, engate da carreta, Start/Stop do motor e OK.

O painel abre direto no navegador (não precisa instalar app) e se adapta à tela: em pé, deitado, celular, tablet ou monitor.

---

## Sumário

- [Sistemas compatíveis](#sistemas-compatíveis)
- [Como funciona](#como-funciona)
- [Instalação e primeiro uso](#instalação-e-primeiro-uso)
- [Configurando os botões para as teclas do seu jogo](#configurando-os-botões-para-as-teclas-do-seu-jogo)
- [Outras configurações](#outras-configurações)
- [Opções de linha de comando](#opções-de-linha-de-comando)
- [Solução de problemas](#solução-de-problemas)
- [API](#api)
- [Compilando a partir do código](#compilando-a-partir-do-código)
- [Criando uma skin](#criando-uma-skin)
- [Licença e créditos](#licença-e-créditos)

---

## Sistemas compatíveis

| Onde | Compatível | Observação |
|---|---|---|
| **PC do jogo (servidor)** | **Windows 10 e Windows 11, 64 bits** | O programa lê a memória do jogo e simula o teclado com recursos exclusivos do Windows. |
| PC com Linux ou macOS | ❌ Não | O plugin de telemetria e a simulação de teclas só existem para Windows. Isso inclui o ETS2/ATS nativo de Linux/macOS. |
| Windows 32 bits / Windows 7 ou 8 | ❌ Não suportado | O executável traz Java 21 de 64 bits. |
| **Jogos** | ETS2 e ATS, versão Windows 64 bits (Steam ou outra instalação) | |
| **Aparelho do painel (cliente)** | Qualquer navegador moderno | Android (Chrome), iPhone/iPad (Safari), PC ou notebook (Chrome, Edge, Firefox). |

O aparelho do painel e o PC do jogo precisam estar **na mesma rede local** (mesmo Wi-Fi/roteador).

---

## Como funciona

```
 ┌───────────── PC com Windows ─────────────┐          ┌──── celular / tablet ────┐
 │                                          │          │                          │
 │  ETS2 / ATS                              │          │   navegador              │
 │    └─ plugin de telemetria (DLL)         │          │    ├─ painel (SVG)       │
 │         │ memória compartilhada          │  Wi-Fi   │    └─ barra de botões    │
 │         ▼                                │◄────────►│                          │
 │  ets2-painel-web.exe  (porta 25555)      │          └──────────────────────────┘
 │    ├─ lê a telemetria e envia ao painel  │
 │    └─ recebe os botões e aperta a tecla  │
 │       correspondente no jogo             │
 └──────────────────────────────────────────┘
```

1. **Plugin de telemetria.** Uma DLL instalada na pasta do jogo publica, a cada quadro, os dados do caminhão numa área de memória compartilhada do Windows: velocidade, rotação, marcha, combustível, luzes, alertas, carga, navegação etc.
2. **Servidor (`ets2-painel-web.exe`).** Lê essa memória, converte para JSON e entrega ao navegador por **WebSocket** (tempo real) ou por HTTP. Ele também serve as páginas do painel. Tudo funciona numa porta só, a **25555**.
3. **Painel no navegador.** Desenha o cluster de instrumentos em SVG e atualiza os ponteiros, números e luzes-espia suavemente.
4. **Botões.** Ao tocar num botão, o navegador pede ao servidor a ação (ex.: `hazard`). O servidor confere as regras de segurança e **simula a tecla configurada** no PC, como se você a tivesse apertado no teclado. As luzes dos botões acompanham o estado real do jogo: freio de mão puxado, motor ligado, carreta engatada, alerta piscando, velocidade do limpador.

### Segurança dos botões

Para evitar que alguém aperte teclas no seu PC indevidamente, o servidor:

- só aceita as **ações listadas** em `config/keys.json` (nenhuma outra tecla pode ser enviada);
- só aceita pedidos vindos da **rede local** (127.x, 10.x, 172.16–31.x, 192.168.x);
- só aperta a tecla se o **ETS2 ou o ATS estiver em primeiro plano** (janela ativa) no PC.

---

## Instalação e primeiro uso

> **Só quer usar?** Não precisa compilar nada. Baixe o programa pronto:
> **[⬇ ets2-painel-web-windows-x64.zip](https://github.com/igor-r-lobo/ets2-painel-web/raw/main/download/ets2-painel-web-windows-x64.zip)** (cerca de 38 MB, pasta [`download/`](download/) deste repositório).
>
> O restante do repositório é o código-fonte, para quem quiser estudar, sugerir melhorias ou criar skins (veja [Compilando a partir do código](#compilando-a-partir-do-código)).

1. Baixe o zip acima e extraia a pasta `ets2-painel-web` em qualquer lugar do PC (ex.: `C:\Jogos\ets2-painel-web`). Clique com o botão direito no zip → **Extrair tudo**. Não rode o programa de dentro do zip.
2. Abra **`ets2-painel-web.exe`**. Não é preciso instalar Java, ele já vem junto.
3. Na primeira vez o programa faz duas coisas:
   - **Instala o plugin de telemetria** no ETS2 e no ATS. Ele procura os jogos em todas as bibliotecas da Steam. Se não encontrar, pergunta a pasta do jogo (ex.: `D:\STEAM\steamapps\common\Euro Truck Simulator 2`). Clique em **Cancelar** para pular um jogo que você não tem.
   - **Libera a porta 25555 no Firewall do Windows**, só para a rede local. O Windows pede permissão de administrador.
4. A janela do programa mostra o **endereço do painel**, por exemplo `http://192.168.0.10:25555/`. Se o PC tiver mais de uma rede, escolha a do Wi-Fi em **Rede**.
5. No celular/tablet, abra esse endereço no navegador e toque na skin desejada.
   - Dica: use "Adicionar à tela inicial" para abrir o painel em tela cheia como se fosse um app.
6. Abra o jogo. Quando entrar na estrada, o painel acende.

Fechar a janela encerra o servidor. Minimizar manda o programa para a **bandeja do Windows** (perto do relógio); clique duas vezes no ícone para reabrir.

Na primeira vez que o jogo carregar o plugin, o ETS2/ATS mostra um aviso sobre o SDK de telemetria. Isso é normal: basta confirmar.

---

## Configurando os botões para as teclas do seu jogo

Os botões do painel funcionam **simulando teclas do teclado**. Por isso, a tecla configurada em `config/keys.json` precisa ser **a mesma** que está definida nos controles do seu jogo.

### Teclas padrão

Já vêm configuradas as teclas padrão do ETS2/ATS:

| Botão no painel | Ação (`keys.json`) | Tecla padrão | Scancode |
|---|---|---|---|
| Freio de mão | `parkbrake` | Espaço | `0x39` |
| Pisca-alerta | `hazard` | F | `0x21` |
| Limpador + (liga / aumenta) | `wiperup` | P | `0x19` |
| Limpador − (reduz / desliga) | `wiperdown` | C | `0x2E` |
| Carreta (engatar / soltar) | `trailer` | T | `0x14` |
| Start/Stop (toque rápido) | `startstop` | Q | `0x10` |
| Start/Stop (segurar) | `engine` | E | `0x12` |
| OK | `ok` | Enter | `0x1C` |

Se você nunca mudou esses controles no jogo, não precisa configurar nada.

### Passo a passo para usar as suas teclas

1. **Veja a tecla no jogo.** No ETS2/ATS, abra **Opções → Controles** e anote a tecla de cada função, por exemplo *Freio de estacionamento*, *Pisca-alerta*, *Limpadores*, *Engatar/Desengatar reboque*, *Partida/Desligar motor* e *Ativar*.
2. **Descubra o scancode da tecla** na [tabela abaixo](#tabela-de-scancodes).
3. **Edite `config/keys.json`** (na pasta do programa) com o Bloco de Notas. Troque o `scancode` da ação. O campo `tecla` é só um nome para você ler e aparece no log da janela. Exemplo, se o seu pisca-alerta está na tecla **H**:

   ```json
   "hazard": { "scancode": "0x23", "tecla": "H", "descricao": "pisca-alerta" },
   ```

4. **Salve e reinicie** o `ets2-painel-web.exe`.
5. **Teste:** abra o jogo, deixe-o em primeiro plano e toque no botão. A janela do programa registra cada botão recebido, por exemplo `21:09:00  192.168.0.15  hazard [H]  ok`.

Regras do arquivo:

- Não mude os **nomes das ações** (`parkbrake`, `hazard`…): a skin usa esses nomes.
- Uma ação removida do arquivo deixa de funcionar e o botão mostra erro.
- O `scancode` pode ser escrito em hexadecimal (`"0x23"`) ou decimal (`"35"`).
- Se o arquivo tiver erro de digitação, o programa registra o problema no log e volta para as teclas padrão.

### Por que scancode e não a letra?

O jogo lê a **posição física** da tecla (scancode), não a letra impressa nela. Por isso a tabela usa as posições do teclado padrão norte-americano.

No **teclado ABNT2** (brasileiro) quase todas as teclas coincidem com o padrão, com algumas diferenças:

| No ABNT2 | Scancode |
|---|---|
| Ç | `0x27` |
| ~ (ao lado do Ç) | `0x28` |
| ´ (acento agudo) | `0x1A` |
| [ | `0x1B` |
| ] | `0x2B` |
| ' (aspas, à esquerda do 1) | `0x29` |
| ; (ao lado do ponto) | `0x35` |
| / ? (ao lado do Shift direito) | `0x73` |

### Tabela de scancodes

| Tecla | Código | Tecla | Código | Tecla | Código | Tecla | Código |
|---|---|---|---|---|---|---|---|
| Esc | `0x01` | Q | `0x10` | A | `0x1E` | Z | `0x2C` |
| 1 | `0x02` | W | `0x11` | S | `0x1F` | X | `0x2D` |
| 2 | `0x03` | E | `0x12` | D | `0x20` | C | `0x2E` |
| 3 | `0x04` | R | `0x13` | F | `0x21` | V | `0x2F` |
| 4 | `0x05` | T | `0x14` | G | `0x22` | B | `0x30` |
| 5 | `0x06` | Y | `0x15` | H | `0x23` | N | `0x31` |
| 6 | `0x07` | U | `0x16` | J | `0x24` | M | `0x32` |
| 7 | `0x08` | I | `0x17` | K | `0x25` | , | `0x33` |
| 8 | `0x09` | O | `0x18` | L | `0x26` | . | `0x34` |
| 9 | `0x0A` | P | `0x19` | Enter | `0x1C` | Espaço | `0x39` |
| 0 | `0x0B` | Tab | `0x0F` | Backspace | `0x0E` | Caps Lock | `0x3A` |
| - | `0x0C` | Shift esq. | `0x2A` | Ctrl esq. | `0x1D` | Alt esq. | `0x38` |
| = | `0x0D` | Shift dir. | `0x36` | | | | |

| Tecla | Código | Tecla | Código | Teclado numérico | Código | Teclado numérico | Código |
|---|---|---|---|---|---|---|---|
| F1 | `0x3B` | F7 | `0x41` | Num 0 | `0x52` | Num 6 | `0x4D` |
| F2 | `0x3C` | F8 | `0x42` | Num 1 | `0x4F` | Num 7 | `0x47` |
| F3 | `0x3D` | F9 | `0x43` | Num 2 | `0x50` | Num 8 | `0x48` |
| F4 | `0x3E` | F10 | `0x44` | Num 3 | `0x51` | Num 9 | `0x49` |
| F5 | `0x3F` | F11 | `0x57` | Num 4 | `0x4B` | Num . | `0x53` |
| F6 | `0x40` | F12 | `0x58` | Num 5 | `0x4C` | Num + / − / * | `0x4E` / `0x4A` / `0x37` |

### Limitações

- **Uma tecla por ação.** Combinações como *Shift + F* não são suportadas. Se o jogo usa uma combinação, troque no jogo por uma tecla simples.
- **Teclas "estendidas" não funcionam:** setas, Insert, Delete, Home, End, Page Up/Down, Ctrl e Alt **direitos**, Enter e `/` do teclado numérico. Use outra tecla para essas funções no jogo.
- O limpador tem 3 velocidades no painel; o jogo só informa ligado/desligado, então o painel conta os toques. Se você mudar o limpador pelo teclado, o painel se reajusta em seguida.

---

## Outras configurações

Arquivo `config/app.properties` (reinicie o programa depois de alterar). O arquivo não tem comentários: esta tabela é a referência de cada chave.

| Chave | Padrão | Para que serve |
|---|---|---|
| `Port` | `25555` | Porta do painel, da API e dos botões. |
| `UseTestTelemetry` | `false` | `true` usa os dados fixos de `Ets2TestTelemetry.json` em vez do jogo (útil para testar skins). |
| `KeysLanOnly` | `true` | Só aceita botões vindos da rede local. |
| `KeysAnyWindow` | `false` | `true` envia teclas para **qualquer** janela ativa. Use só para testes. |
| `KeyPressMs` | `80` | Quanto tempo a tecla fica pressionada (ms). Aumente se o jogo "perder" toques, ex.: com FPS baixo. |
| `KeyReleaseMs` | `40` | Pausa depois de soltar a tecla (ms). |
| `BroadcastUrl` | vazio | URL que recebe a telemetria por POST periodicamente (opcional). |
| `BroadcastRate` | `10` | Intervalo do broadcast, em segundos (1 a 86400). |
| `BroadcastUserId` / `BroadcastUserPassword` | | Enviados nos cabeçalhos `X-UserId` / `X-UserPassword` (Base64). |

Também há `config/settings.json`, criado pelo próprio programa com as pastas dos jogos e a rede escolhida. Não é preciso editá-lo.

---

## Opções de linha de comando

| Opção | Efeito |
|---|---|
| `-uninstall` | Remove o plugin dos jogos e a regra de firewall. |
| `--sem-janela` | Roda só no console (sem janela, sem bandeja, sem assistente de instalação). |
| `--porta=25560` | Usa outra porta nesta execução. |
| `--dados-teste` | Usa `Ets2TestTelemetry.json` em vez do jogo nesta execução. |
| `--qualquer-janela` | Envia teclas para qualquer janela ativa (**só para testes**). |

Exemplo: `ets2-painel-web.exe --sem-janela --dados-teste`

---

## Solução de problemas

| Sintoma | O que fazer |
|---|---|
| O celular não abre o endereço | Confira se estão na mesma rede Wi-Fi e se escolheu a rede certa na janela. Se usa antivírus/firewall de terceiros, libere a porta TCP 25555. |
| "Jogo não está rodando" na janela | Abra o ETS2/ATS. |
| "Jogo aberto, aguardando o plugin" | O plugin não foi carregado: use **Servidor → Reinstalar plugin do jogo** e reinicie o jogo. |
| Botão mostra "o jogo não está em primeiro plano" | Clique na janela do jogo no PC para deixá-la ativa. |
| Botão não faz nada no jogo, mas o log diz `ok` | A tecla em `keys.json` não é a mesma dos controles do jogo; veja [Configurando os botões](#configurando-os-botões-para-as-teclas-do-seu-jogo). Se for, aumente `KeyPressMs`. |
| Os dois bipes do limite de velocidade não tocam | Toque uma vez na tela depois de abrir ou recarregar o painel: o navegador só libera som após um toque. Confira também o volume e o modo silencioso do aparelho. |
| "Não foi possível abrir a porta 25555" | Já existe outro programa usando a porta (ou outra cópia aberta). Feche-o ou use `Port` / `--porta=` diferentes. |

O log completo fica em `ets2-painel-web.log`, na pasta do programa.

---

## API

Para quem quer criar skins ou integrar outros programas:

| Rota | Descrição |
|---|---|
| `GET /` | Menu de skins. |
| `GET /config.json` | Lista de skins instaladas. |
| `GET` ou `POST /api/ets2/telemetry` | JSON com toda a telemetria (`game`, `truck`, `trailer1`…`trailer10`, `job`, `cargo`, `navigation` e eventos). Exemplo completo em `Ets2TestTelemetry.json`. |
| `WS /api/ws` | WebSocket: envie o texto `r` e receba o JSON. Envie `r` de novo a cada resposta para manter o fluxo. |
| `GET /api/keys/ping` | `{"ok":true,"jogoEmFoco":true}` |
| `GET /api/keys/{acao}` | Aperta a tecla da ação. Respostas: `200` ok · `403` fora da rede local · `404` ação desconhecida · `409` jogo não está em primeiro plano. |

---

## Compilando a partir do código

Requisitos: **Windows 10/11 64 bits** e **JDK 21** (recomendado: Eclipse Temurin). O Maven é baixado automaticamente pelo wrapper (`mvnw.cmd`).

```
build.bat
```

Gera `dist\ets2-painel-web\` com `ets2-painel-web.exe`, o Java embutido (só com os módulos usados), `html\`, `config\` e `plugins\`. Essa pasta pode ser copiada para outro PC. No fim, o mesmo conteúdo é compactado em `download\ets2-painel-web-windows-x64.zip`, o arquivo oferecido para download no início deste README. Ao publicar uma nova versão, rode `build.bat` e faça commit do zip atualizado junto com o código.

- Só compilar e rodar os testes: `mvnw.cmd test`
- Rodar sem empacotar: `mvnw.cmd package` e depois `java -jar target\ets2-painel-web.jar` (na pasta do projeto)

### Estrutura do código

```
src/main/java/ets2painelweb/
  App.java          ponto de entrada e opções de linha de comando
  config/           AppConfig (app.properties) e PersistedSettings (settings.json)
  telemetry/        GameSharedMemoryReader (JNA), TelemetryStructLayout, TelemetryJsonMapper, TelemetryJsonSource
  keys/             KeyActionWhitelist, GameKeyPressService, LocalNetworkAddresses, WindowsScancodeKeySender (SendInput)
  web/              WebServer: HTTP e WebSocket (Javalin)
  setup/            FirstRunSetup, PluginInstaller, SteamLibraryLocator, LocalSubnetFirewallRule (UAC)
  broadcast/        TelemetryBroadcaster: envio periódico opcional da telemetria
  ui/               MainWindow (Swing) e ícone na bandeja
src/main/resources/
  telemetry-layout.json   posição de cada campo na memória do plugin
html/               menu, núcleo do painel e skins (JavaScript/SVG)
config/             app.properties e keys.json
plugins/            plugin de telemetria do jogo (DLL)
tools/layout-gen/   gera o telemetry-layout.json a partir da definição da struct do plugin
tools/icon-gen/     gera o ícone (app.ico e app-icon.png): java tools\icon-gen\IconGen.java
packaging/          ícone do executável (app-icon.svg é o desenho de referência)
```

O código não tem comentários de propósito: os nomes de classes, métodos e variáveis devem se explicar sozinhos, e a documentação fica neste README.

### Memória compartilhada

O plugin publica uma estrutura de 21.520 bytes em `Local\SimTelemetrySCS`. O arquivo `telemetry-layout.json` descreve a posição e o tipo de cada campo. Ele é gerado por `tools/layout-gen/gerar.bat` com o compilador C# que já vem no Windows, a partir da definição da estrutura do plugin, para que a leitura fique byte a byte igual à escrita.

---

## Criando uma skin

1. Copie a pasta `html/skins/template` para `html/skins/<nome-da-skin>` (só letras minúsculas, números e `-`).
2. Em `config.json`, troque `name` (igual ao nome da pasta), `title` e `author`. Deixe `width` e `height` em `-1`: o tamanho é responsivo e o kit ajusta o painel e a barra de botões a qualquer tela.
3. Não mexa no `dashboard.html`: ele só tem os quatro espaços que o kit usa (`#cl-cluster`, `#cl-root`, `#cl-status` e `#cl-controls`).
4. Em `dashboard.js`, `build(k)` devolve o SVG do painel e `render(k, data)` atualiza os valores a cada quadro.
5. Cores do fundo e da barra de botões: variáveis CSS no `dashboard.css` (a lista completa, com os valores padrão, está em `html/scripts/cluster-kit.css`).
6. Para a miniatura do menu, salve um print do painel como `dashboard.jpg` (cerca de 600x340).
7. Para testar sem o jogo: `ets2-painel-web.exe --dados-teste` e edite `Ets2TestTelemetry.json` à vontade (é relido a cada pedido).

### Registro da skin

```js
Cluster.create({
    width: 1920,          // tamanho do desenho (viewBox do SVG)
    height: 720,
    forceMph: false,      // true = sempre milhas; false = km/h no ETS2 e mph no ATS
    build: build,
    render: render,
    filter: function (k, data) { },        // opcional: ajusta os dados antes da interpolação
    init: function (k, skinConfig) { },    // opcional: roda uma vez depois de montar a tela
    keys: { labels: { parkbrake: 'PARK BRAKE' } }   // opcional; keys: false remove a barra de botões
});
```

Uma variante que só muda opções reaproveita outra skin: `Cluster.useBaseSkinWithOverrides('default', { forceMph: true })` (veja `default-mph`).

### O contexto `k` (recebido em `build` e `render`)

| Membro | Para que serve |
|---|---|
| `k.mph`, `k.kmToCurrentUnit` | `true` quando a unidade é milhas; fator para converter km na unidade atual. |
| `k.u.speed`, `k.u.dist`, `k.u.temp`, `k.u.vol`, `k.u.cons`, `k.u.press` | Textos das unidades atuais. |
| `k.el.<nome>` | Elemento do SVG cujo id é `c-<nome>`. |
| `k.on` | Parte elétrica ligada. Com ela desligada, o kit põe a classe `cl-off` no SVG: elementos com classe `lit` escurecem, `lcd` somem e as luzes-espia apagam. |

**Desenho** (devolvem texto SVG para juntar no `build`; ângulos em graus, 0 = para cima, sentido horário):

| Função | Desenha |
|---|---|
| `k.text(x, y, texto, { id, size, fill, anchor, weight, family, ls, cls })` | Texto. |
| `k.dial({ id, cx, cy, r, min, max, a0, a1, major, minor, label, labelSize, zones, needle })` | Mostrador com marcas, números e ponteiro. `zones: [{ from, to, color }]`, `needle: { color, len, tail, w, hub }`. |
| `k.needle(id, cx, cy, a0, { color, len, tail, w, tip, hub })` | Só o ponteiro. |
| `k.arcBar({ id, cx, cy, r, a0, a1, w, color, bg })` | Barra em arco. |
| `k.bar({ id, x, y, w, h, color, bg, rx, vertical })` | Barra reta. |
| `k.icon(nome, x, y, cor, id, escala)` | Ícone (lista em `Cluster.icons`). |
| `k.warningLight(nome, x, y, cor, id, escala, 'dim')` | Luz-espia: invisível apagada; com `'dim'` fica levemente visível. |
| `k.polarFromTopClockwise(cx, cy, r, graus)`, `k.arcPath(cx, cy, r, a0, a1)` | Geometria. |

**Atualização** (no `render`; só mexem no DOM quando o valor muda):

- `k.setDial(id, valor)`, `k.setArc(id, 0..1)`, `k.setBar(id, 0..1)`
- `k.setText(nome, texto)`, `k.setAttr(nome, atributo, valor)`, `k.toggle(nome, ligado)`
- `k.fillStandardTextsAndWarningLights(data)` preenche sozinho os ids padrão que existirem no desenho:
  - textos: `speedVal gearText gearMode gearNum odo tripVal clock weekday rest eta jobLeft deadline dist cruise temp oilTemp fuelPct fuelAmount avg range adbluePct limit/limitVal airVal voltVal oilPress jobFrom jobTo cargoName income truckName`;
  - luzes-espia: `blinkL blinkR hazard park low high beacon pbrake air oil water batt fuelWarn adblueWarn ret mbrake cruiseOn wipersOn trailerOn engineOn`.

**Valores prontos:** `k.speed(t)`, `k.gearDisplay(t)`, `k.fuelFrac(t)`, `k.adblueFrac(t)`, `k.fuelRangeOrNull(t)`, `k.averageConsumptionText(t)`, `k.temp(c)`, `k.vol(l)`, `k.press(psi)`, `k.routeDistanceText(metros)`. Em `data.derived` vêm `clock`, `weekday`, `rest`, `eta`, `jobLeft`, `deadline`, `routeProgress` e `trip`.

O hodômetro parcial T1 zera ao tocar num elemento com a classe `cl-trip-reset`. Os números chegam já interpolados pelo núcleo, então os ponteiros se movem suavemente.

---

## Licença e créditos

Distribuído sob a licença **GPL-3.0** (veja `LICENSE`).

O plugin de telemetria (`plugins/ets2-telemetry-server.dll`) e a definição da estrutura de memória em `tools/layout-gen/` vêm do projeto [ETS2 Telemetry Server](https://github.com/Funbit/ets2-telemetry-server) (GPL-3.0). Euro Truck Simulator 2 e American Truck Simulator são marcas da SCS Software; este projeto não tem vínculo com a SCS.
