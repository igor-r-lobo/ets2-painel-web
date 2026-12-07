//
// Generic Dashboard - skin generica do ETS2 Painel Web (cluster-kit)
//
// Dois mostradores grandes (velocidade e rotacao) e uma coluna central com
// marcha, luzes-espia, niveis e informacoes da viagem. Tema azul-ciano.
// A variante default-mph reaproveita este arquivo com forceMph: true.
//

(function () {
    var ACC = '#29b6f6', TXT = '#e6edf3', DIM = '#7d8b99', RED = '#ff4d3a', GREEN = '#3ddc84', AMBER = '#ffb020', BLUE = '#4d8dff';

    var build = function (k) {
        var s = [];
        var vmax = k.mph ? 90 : 140;
        s.push('<defs>' +
            '<linearGradient id="d-bg" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#1c2530"/><stop offset="1" stop-color="#0a0e13"/></linearGradient>' +
            '<radialGradient id="d-face" cx="50%" cy="40%" r="60%"><stop offset="0" stop-color="#1a2330"/><stop offset="1" stop-color="#080b0f"/></radialGradient>' +
            '<linearGradient id="d-ring" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#4a5868"/><stop offset="0.5" stop-color="#1d252e"/><stop offset="1" stop-color="#3a4654"/></linearGradient>' +
            '</defs>');
        s.push('<rect x="4" y="4" width="1912" height="712" rx="40" fill="url(#d-bg)" stroke="#2a3542" stroke-width="3"/>');

        // ---- mostradores ----
        [400, 1520].forEach(function (cx) {
            s.push('<circle cx="' + cx + '" cy="370" r="318" fill="url(#d-ring)" filter="url(#f-shadow)"/>');
            s.push('<circle cx="' + cx + '" cy="370" r="300" fill="url(#d-face)"/>');
            s.push('<path class="lit" d="' + k.arcPath(cx, 370, 292, -135, 135) + '" fill="none" stroke="' + ACC + '" stroke-width="3" opacity="0.7"/>');
        });
        s.push('<g class="lit">' + k.dial({
            id: 'spd', cx: 400, cy: 370, r: 285, min: 0, max: vmax, a0: -135, a1: 135,
            major: 10, minor: 5, label: k.mph ? 10 : 20, labelSize: 40, labelR: 205,
            majorColor: TXT, minorColor: '#6d7a88', labelColor: TXT, majorLen: 30, minorLen: 16
        }) + '</g>');
        s.push('<g class="lit">' + k.dial({
            id: 'rpm', cx: 1520, cy: 370, r: 285, min: 0, max: 3000, a0: -135, a1: 135,
            major: 500, minor: 100, label: 500, labelSize: 40, labelR: 205, fmt: function (v) { return v / 100; },
            majorColor: TXT, minorColor: '#6d7a88', labelColor: TXT, majorLen: 30, minorLen: 16,
            zones: [{ from: 1000, to: 1600, color: GREEN, w: 10, opacity: 0.7 }, { from: 2300, to: 3000, color: RED, w: 10, opacity: 0.85 }]
        }) + '</g>');
        s.push(k.text(400, 470, '0', { id: 'c-speedVal', size: 86, anchor: 'middle', fill: '#fff', weight: 300, cls: 'lit' }));
        s.push(k.text(400, 510, k.u.speed, { size: 26, anchor: 'middle', fill: DIM }));
        s.push(k.text(1520, 470, '0', { id: 'c-rpmVal', size: 70, anchor: 'middle', fill: '#fff', weight: 300, cls: 'lit' }));
        s.push(k.text(1520, 510, 'rpm', { size: 26, anchor: 'middle', fill: DIM }));
        s.push(k.text(1520, 290, 'x100', { size: 24, anchor: 'middle', fill: DIM }));
        // ponteiros por cima de tudo
        var nd = { color: '#ff5a1f', len: 268, tail: 40, w: 14, tip: 3, hub: 30, hubColor: '#202a35', hubStroke: '#3c4a5a', glow: true };
        s.push(k.needle('spd', 400, 370, -135, nd));
        s.push(k.needle('rpm', 1520, 370, -135, nd));

        // ---- coluna central ----
        s.push('<rect x="760" y="60" width="400" height="600" rx="26" fill="#0a0f14" stroke="#25303c" stroke-width="2"/>');
        s.push(k.tt('blinkerL', 810, 110, GREEN, 'c-blinkL'));
        s.push(k.tt('blinkerR', 1110, 110, GREEN, 'c-blinkR'));
        s.push(k.tt('hazard', 960, 110, RED, 'c-hazard'));
        var row1 = [['parking', 'c-park', GREEN], ['lowBeam', 'c-low', GREEN], ['highBeam', 'c-high', BLUE], ['beacon', 'c-beacon', AMBER], ['cruise', 'c-cruiseOn', GREEN]];
        var row2 = [['parkBrake', 'c-pbrake', RED], ['brakeWarn', 'c-air', RED], ['oil', 'c-oil', RED], ['water', 'c-water', RED], ['battery', 'c-batt', RED]];
        row1.forEach(function (r, i) { s.push(k.tt(r[0], 830 + i * 65, 180, r[2], r[1], 0.9, 'dim')); });
        row2.forEach(function (r, i) { s.push(k.tt(r[0], 830 + i * 65, 240, r[2], r[1], 0.9, 'dim')); });

        s.push('<text x="960" y="385" text-anchor="middle" class="lit"><tspan id="c-gearMode" font-size="56" fill="' + ACC + '">A</tspan>' +
            '<tspan id="c-gearNum" dx="12" font-size="120" font-weight="300" fill="#fff">N</tspan></text>');
        s.push(k.tt('retarder', 815, 300, '#fff', 'c-ret', 0.85));
        s.push(k.tt('motorBrake', 1105, 300, '#fff', 'c-mbrake', 0.85));

        // niveis
        var lvl = function (y, icon, id, color, labelId) {
            return k.icon(icon, 815, y, DIM, null, 0.7) +
                k.bar({ id: id, x: 850, y: y - 8, w: 200, h: 16, rx: 8, bg: '#1d2631', color: color }) +
                k.text(1130, y + 9, '--', { id: labelId, size: 26, anchor: 'end', fill: TXT });
        };
        s.push(lvl(430, 'fuel', 'fuelBar', ACC, 'c-fuelPct'));
        s.push(lvl(480, 'adblue', 'adBar', BLUE, 'c-adbluePct'));
        s.push(k.icon('water', 815, 530, DIM, null, 0.7) + k.bar({ id: 'tempBar', x: 850, y: 522, w: 200, h: 16, rx: 8, bg: '#1d2631', color: GREEN }) +
            '<text x="1130" y="539" text-anchor="end" font-size="26" fill="' + TXT + '"><tspan id="c-temp">--</tspan>' + k.u.temp + '</text>');

        s.push('<line x1="790" y1="570" x2="1130" y2="570" stroke="#25303c" stroke-width="2"/>');
        s.push(k.icon('cruise', 810, 612, DIM, null, 0.7));
        s.push('<text x="840" y="622" font-size="30" fill="' + TXT + '"><tspan id="c-cruise">--</tspan><tspan font-size="18" fill="' + DIM + '" dx="6">' + k.u.speed + '</tspan></text>');
        s.push(k.icon('road', 990, 612, DIM, null, 0.7));
        s.push('<text x="1020" y="622" font-size="30" fill="' + TXT + '"><tspan id="c-dist">--</tspan><tspan font-size="18" fill="' + DIM + '" dx="6">' + k.u.dist + '</tspan></text>');

        // limite de velocidade (entre o velocimetro e a coluna)
        s.push('<g id="c-limit" class="tt" transform="translate(700,100)"><circle r="40" fill="#fff" stroke="#e1251b" stroke-width="9"/>' +
            k.text(0, 13, '--', { id: 'c-limitVal', size: 36, anchor: 'middle', fill: '#111', weight: 700 }) + '</g>');

        // ---- rodape ----
        s.push(k.icon('clock', 140, 670, DIM, null, 0.7));
        s.push(k.text(170, 682, '--:--', { id: 'c-clock', size: 32, fill: TXT }));
        s.push(k.icon('rest', 330, 670, DIM, null, 0.75));
        s.push(k.text(360, 682, '--:--', { id: 'c-rest', size: 32, fill: TXT }));
        s.push('<g class="cl-trip-reset"><rect x="1420" y="640" width="200" height="60" fill="transparent"/>' +
            '<text x="1600" y="682" text-anchor="end" font-size="32" fill="' + TXT + '"><tspan font-size="18" fill="' + DIM + '">T1 </tspan><tspan id="c-tripVal">0</tspan></text></g>');
        s.push('<text x="1800" y="682" text-anchor="end" font-size="32" fill="' + TXT + '"><tspan id="c-odo">0</tspan><tspan font-size="18" fill="' + DIM + '" dx="6">' + k.u.dist + '</tspan></text>');
        return s.join('');
    };

    var render = function (k, data) {
        var t = data.truck || {};
        k.setDial('spd', k.speed(t));
        k.setDial('rpm', t.engineRpm);
        k.setText('rpmVal', Math.round((t.engineRpm || 0) / 10) * 10);
        k.setBar('fuelBar', k.fuelFrac(t));
        k.setAttr('fuelBar', 'fill', t.fuelWarningOn ? AMBER : ACC);
        k.setBar('adBar', k.adblueFrac(t));
        k.setBar('tempBar', ((t.waterTemperature || 0) - 40) / 80);
        k.setAttr('tempBar', 'fill', t.waterTemperatureWarningOn ? RED : GREEN);
        k.updateCommon(data);
    };

    Cluster.create({
        width: 1920,
        height: 720,
        forceMph: false,
        build: build,
        render: render
    });
})();
