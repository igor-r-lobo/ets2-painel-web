//
// =============================================================================
//  TEMPLATE - modelo documentado para criar uma skin nova (cluster-kit)
// =============================================================================
//
// COMO CRIAR UMA SKIN
//  1. Copie a pasta skins/template para skins/<nome-da-skin> (so letras
//     minusculas, numeros e "-").
//  2. Em config.json troque "name" (= nome da pasta), "title" e "author".
//     Deixe "width" e "height" em -1: o tamanho e responsivo (o kit ajusta o
//     painel e a barra de teclas a qualquer tela).
//  3. Nao mexa no dashboard.html: ele so tem os quatro "buracos" que o kit usa
//     (#cl-cluster, #cl-root, #cl-status e #cl-controls).
//  4. Desenhe o painel em build() e atualize-o em render() (abaixo).
//  5. Cores da barra de teclas e do fundo: variaveis CSS no dashboard.css
//     (lista completa e valores padrao no scripts/cluster-kit.css).
//  6. Para a miniatura do menu, salve um print do painel como dashboard.jpg
//     (cerca de 600x340).
//  Teste sem o jogo: rode o servidor com --dados-teste (usa Ets2TestTelemetry.json).
//
// O CONTEXTO "k" (recebido em build e render)
//  k.mph / k.kv         true em milhas (ATS ou forceMph) / fator km -> unidade atual
//  k.u.speed, k.u.dist, k.u.temp, k.u.vol, k.u.cons, k.u.press   textos das unidades
//  k.el.<nome>          elemento do SVG cujo id e "c-<nome>"
//  k.on                 parte eletrica ligada (o kit poe a classe "cl-off" no SVG
//                       quando desliga: elementos com classe "lit" escurecem,
//                       "lcd" somem e luzes-espia apagam)
//
//  Desenho (devolvem texto SVG para juntar no build):
//    k.text(x, y, texto, { id, size, fill, anchor, weight, family, ls, cls })
//    k.dial({ id, cx, cy, r, min, max, a0, a1, major, minor, label, labelSize, ...,
//             zones: [{ from, to, color }], needle: { color, len, w, hub } })
//                                         mostrador com marcas, numeros e ponteiro
//    k.needle(id, cx, cy, a0, { color, len, tail, w, tip, hub })   so o ponteiro
//    k.arcBar({ id, cx, cy, r, a0, a1, w, color, bg })              barra em arco
//    k.bar({ id, x, y, w, h, color, bg, rx, vertical })             barra reta
//    k.icon(nome, x, y, cor, id, escala)   icone (lista em Cluster.icons)
//    k.tt(nome, x, y, cor, id, escala, 'dim')   luz-espia (invisivel apagada;
//                                         com 'dim' fica levemente visivel)
//    k.polar(cx, cy, r, graus), k.arcPath(cx, cy, r, a0, a1)   geometria
//    (angulos em graus, 0 = para cima, sentido horario)
//
//  Atualizacao (no render, so mexem no DOM quando o valor muda):
//    k.setDial(id, valor)  k.setArc(id, 0..1)  k.setBar(id, 0..1)
//    k.setText(nome, texto)  k.setAttr(nome, atributo, valor)  k.toggle(nome, ligado)
//    k.updateCommon(data)  preenche sozinho os ids padrao que existirem:
//        speedVal gearText gearMode gearNum odo tripVal clock weekday rest eta
//        jobLeft deadline dist cruise temp oilTemp fuelPct fuelAmount avg range
//        adbluePct limit/limitVal airVal voltVal oilPress jobFrom jobTo cargoName
//        income truckName
//      e as luzes-espia: blinkL blinkR hazard park low high beacon pbrake air
//        oil water batt fuelWarn adblueWarn ret mbrake cruiseOn wipersOn
//        trailerOn engineOn
//
//  Valores prontos: k.speed(t), k.gear(t), k.fuelFrac(t), k.adblueFrac(t),
//    k.range(t), k.consumption(t), k.temp(c), k.vol(l), k.press(psi), k.distText(m)
//  data.derived: clock, weekday, rest, eta, jobLeft, deadline, routeProgress, trip
//  O hodometro parcial T1 zera ao tocar num elemento com classe "cl-trip-reset".
//  Os numeros chegam ja interpolados pelo nucleo (ponteiros se movem suavemente).
//

(function () {
    var TXT = '#f2f4f7', DIM = '#8a94a0', ACC = '#7c5cff', GREEN = '#3bd67f', RED = '#ff4433', BLUE = '#4d8dff';

    // build(k): devolve o conteudo do SVG (viewBox 0 0 width height, definidos abaixo)
    var build = function (k) {
        var s = [];
        s.push('<rect width="1920" height="720" rx="40" fill="#101318" stroke="#232a33" stroke-width="3"/>');

        // velocimetro: escala muda sozinha com a unidade (k.mph)
        s.push('<circle cx="480" cy="380" r="300" fill="#0a0c10" stroke="#262d36" stroke-width="6"/>');
        s.push('<g class="lit">' + k.dial({
            id: 'spd', cx: 480, cy: 380, r: 280, min: 0, max: k.mph ? 90 : 140, a0: -135, a1: 135,
            major: 10, minor: 5, label: k.mph ? 10 : 20, labelSize: 40,
            majorColor: TXT, minorColor: '#555f6b', labelColor: TXT,
            needle: { color: ACC, len: 260, tail: 40, w: 14, hub: 30, hubColor: '#1c2129', glow: true }
        }) + '</g>');
        s.push(k.text(480, 480, '0', { id: 'c-speedVal', size: 80, anchor: 'middle', fill: TXT, cls: 'lit' }));
        s.push(k.text(480, 520, k.u.speed, { size: 26, anchor: 'middle', fill: DIM }));

        // textos padrao (preenchidos por k.updateCommon)
        s.push(k.text(1100, 250, 'N', { id: 'c-gearText', size: 150, fill: TXT, weight: 300 }));
        s.push('<text x="1100" y="340" font-size="36" fill="' + TXT + '"><tspan id="c-temp">--</tspan><tspan fill="' + DIM + '">' + k.u.temp + '</tspan></text>');
        s.push(k.text(1100, 400, '--:--', { id: 'c-clock', size: 36, fill: TXT }));

        // barra de combustivel (atualizada no render com k.setBar)
        s.push(k.icon('fuel', 1115, 470, DIM, null, 0.8));
        s.push(k.bar({ id: 'fuelBar', x: 1150, y: 460, w: 500, h: 20, rx: 10, bg: '#222932', color: ACC }));
        s.push(k.text(1700, 478, '--', { id: 'c-fuelPct', size: 28, fill: TXT }));

        // luzes-espia
        s.push(k.tt('blinkerL', 1130, 580, GREEN, 'c-blinkL'));
        s.push(k.tt('lowBeam', 1210, 580, GREEN, 'c-low', 1, 'dim'));
        s.push(k.tt('highBeam', 1290, 580, BLUE, 'c-high', 1, 'dim'));
        s.push(k.tt('parkBrake', 1370, 580, RED, 'c-pbrake', 1, 'dim'));
        s.push(k.tt('hazard', 1450, 580, RED, 'c-hazard'));
        s.push(k.tt('blinkerR', 1530, 580, GREEN, 'c-blinkR'));

        // hodometro parcial: toque zera
        s.push('<g class="cl-trip-reset"><rect x="1100" y="620" width="400" height="70" fill="transparent"/>' +
            '<text x="1110" y="670" font-size="32" fill="' + TXT + '"><tspan fill="' + DIM + '">T1 </tspan><tspan id="c-tripVal">0</tspan> ' + k.u.dist + '</text></g>');
        return s.join('');
    };

    // render(k, data): chamado a cada quadro com a telemetria (formato em Ets2TestTelemetry.json)
    var render = function (k, data) {
        var t = data.truck || {};
        k.setDial('spd', k.speed(t));
        k.setBar('fuelBar', k.fuelFrac(t));
        k.updateCommon(data);
    };

    Cluster.create({
        width: 1920,          // tamanho do desenho (viewBox do SVG)
        height: 720,
        forceMph: false,      // true = sempre milhas (senao: km/h no ETS2, mph no ATS)
        build: build,
        render: render
        // opcionais:
        //   filter: function (k, data) { }   prepara dados antes do render (antes da interpolacao)
        //   init: function (k, skinConfig) { }   roda uma vez depois de montar a tela
        //   keys: false                       sem barra de teclas
        //   keys: { labels: { parkbrake: 'PARK BRAKE' } }   troca os nomes dos botoes
    });
})();
