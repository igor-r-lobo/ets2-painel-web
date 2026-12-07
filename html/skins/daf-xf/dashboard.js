//
// DAF XF - skin analogica do ETS2 Painel Web (cluster-kit)
//
// Conta-giros e velocimetro com aro azul DAF e ponteiros brancos de ponta
// vermelha; entre eles um display largo azulado (velocidade digital, marcha,
// computador de bordo) ladeado por barras verticais de combustivel e
// temperatura.
//

(function () {
    var TXT = '#f3f6fa', DIM = '#8fa0b4', BLUE = '#1f6fd6', DAF = '#0f4c9c', RED = '#ff3b30', GREEN = '#33d17a', AMBER = '#ffb020';

    var bezel = function (k, s, cx, cy) {
        s.push('<circle cx="' + cx + '" cy="' + cy + '" r="292" fill="url(#x-rim)" filter="url(#f-shadow)"/>');
        s.push('<circle cx="' + cx + '" cy="' + cy + '" r="276" fill="#07090c"/>');
        s.push('<circle cx="' + cx + '" cy="' + cy + '" r="270" fill="url(#x-face)"/>');
        s.push('<circle class="lit" cx="' + cx + '" cy="' + cy + '" r="262" fill="none" stroke="' + BLUE + '" stroke-width="4" opacity="0.8"/>');
    };

    // ponteiro branco com ponta vermelha
    var needle = function (k, id, cx, cy, a0) {
        return '<g id="c-' + id + 'N" transform="rotate(' + a0 + ' ' + cx + ' ' + cy + ')">' +
            '<polygon points="' + (cx - 7) + ',' + (cy + 44) + ' ' + (cx - 2) + ',' + (cy - 240) + ' ' + (cx + 2) + ',' + (cy - 240) + ' ' + (cx + 7) + ',' + (cy + 44) + '" fill="#f5f7fa"/>' +
            '<polygon points="' + (cx - 3.2) + ',' + (cy - 170) + ' ' + (cx - 2) + ',' + (cy - 240) + ' ' + (cx + 2) + ',' + (cy - 240) + ' ' + (cx + 3.2) + ',' + (cy - 170) + '" fill="' + RED + '"/>' +
            '<circle cx="' + cx + '" cy="' + cy + '" r="30" fill="' + DAF + '" stroke="#c9d6e6" stroke-width="3"/></g>';
    };

    var build = function (k) {
        var s = [];
        var vmax = k.mph ? 80 : 125;
        s.push('<defs>' +
            '<linearGradient id="x-bg" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#262a30"/><stop offset="1" stop-color="#0b0c0f"/></linearGradient>' +
            '<linearGradient id="x-rim" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#d4dbe3"/><stop offset="0.5" stop-color="#4a525c"/><stop offset="1" stop-color="#a9b2bd"/></linearGradient>' +
            '<radialGradient id="x-face" cx="50%" cy="40%" r="65%"><stop offset="0" stop-color="#1c222a"/><stop offset="1" stop-color="#05070a"/></radialGradient>' +
            '<linearGradient id="x-lcd" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#0f2f5c"/><stop offset="0.5" stop-color="#0a1e3d"/><stop offset="1" stop-color="#050f20"/></linearGradient>' +
            '</defs>');
        s.push('<rect width="1920" height="720" rx="44" fill="url(#x-bg)"/>');
        // faixas azuis DAF
        s.push('<path d="M0,690 L560,690 L600,650 L1320,650 L1360,690 L1920,690" fill="none" stroke="' + DAF + '" stroke-width="8"/>');
        s.push('<path d="M0,706 L1920,706" stroke="' + BLUE + '" stroke-width="3" opacity="0.6"/>');

        // ---- conta-giros ----
        bezel(k, s, 380, 360);
        s.push('<g class="lit">' + k.dial({
            id: 'rpm', cx: 380, cy: 360, r: 256, min: 0, max: 2500, a0: -130, a1: 130,
            major: 500, minor: 100, label: 500, labelSize: 46, labelR: 186, fmt: function (v) { return v / 100; },
            majorColor: TXT, minorColor: '#9aa6b4', labelColor: TXT, majorLen: 30, minorLen: 14, majorW: 5,
            zones: [{ from: 1000, to: 1450, color: GREEN, w: 8, r: 220 }, { from: 2100, to: 2500, color: RED, w: 8, r: 220 }]
        }) + '</g>');
        s.push(k.text(380, 290, 'x100 rpm', { size: 22, anchor: 'middle', fill: DIM }));
        s.push(k.text(380, 470, '0', { id: 'c-rpmVal', size: 40, anchor: 'middle', fill: TXT, cls: 'lit' }));

        // ---- velocimetro ----
        bezel(k, s, 1540, 360);
        s.push('<g class="lit">' + k.dial({
            id: 'spd', cx: 1540, cy: 360, r: 256, min: 0, max: vmax, a0: -130, a1: 130,
            major: 10, minor: 5, label: k.mph ? 10 : 20, labelSize: 46, labelR: 186,
            majorColor: TXT, minorColor: '#9aa6b4', labelColor: TXT, majorLen: 30, minorLen: 14, majorW: 5
        }) + '</g>');
        s.push(k.text(1540, 290, k.u.speed, { size: 24, anchor: 'middle', fill: DIM }));
        s.push(k.text(1540, 470, '0', { id: 'c-cruiseBig', size: 32, anchor: 'middle', fill: GREEN }));
        s.push(needle(k, 'rpm', 380, 360, -130));
        s.push(needle(k, 'spd', 1540, 360, -130));

        // ---- display central largo ----
        s.push('<rect x="700" y="90" width="520" height="520" rx="26" fill="#030406" stroke="url(#x-rim)" stroke-width="5"/>');
        s.push('<g class="lcd"><rect x="716" y="106" width="488" height="488" rx="16" fill="url(#x-lcd)"/>');
        s.push(k.text(740, 150, '--:--', { id: 'c-clock', size: 30, fill: TXT }));
        s.push(k.text(960, 150, 'DAF', { size: 34, anchor: 'middle', fill: '#fff', weight: 800, ls: 6 }));
        s.push('<text x="1180" y="150" text-anchor="end" font-size="30" fill="' + TXT + '"><tspan id="c-temp">--</tspan><tspan font-size="20" fill="' + DIM + '">' + k.u.temp + '</tspan></text>');
        s.push(k.text(960, 300, '0', { id: 'c-speedVal', size: 140, anchor: 'middle', fill: '#fff', weight: 300 }));
        s.push(k.text(960, 340, k.u.speed, { size: 26, anchor: 'middle', fill: DIM }));
        s.push('<text x="960" y="420" text-anchor="middle"><tspan id="c-gearMode" font-size="40" fill="#7fb7ff">A</tspan><tspan id="c-gearNum" dx="10" font-size="64" fill="#fff">N</tspan></text>');
        s.push('<line x1="760" y1="445" x2="1160" y2="445" stroke="#1f4a85" stroke-width="2"/>');
        var cell = function (x, icon, id, unit) {
            return k.icon(icon, x, 485, DIM, null, 0.7) +
                '<text x="' + (x + 30) + '" y="496" font-size="28" fill="' + TXT + '"><tspan id="' + id + '">--</tspan><tspan font-size="16" fill="' + DIM + '" dx="4">' + unit + '</tspan></text>';
        };
        s.push(cell(780, 'consumption', 'c-avg', k.u.cons));
        s.push(cell(990, 'range', 'c-range', k.u.dist));
        s.push(cell(780, 'road', 'c-dist', k.u.dist).replace(/485/g, '540').replace(/496/g, '551'));
        s.push(cell(990, 'pin', 'c-eta', 'h').replace(/485/g, '540').replace(/496/g, '551'));
        s.push('<g class="cl-trip-reset"><rect x="730" y="560" width="200" height="34" fill="transparent"/>' +
            '<text x="740" y="586" font-size="22" fill="' + DIM + '">T1 <tspan id="c-tripVal" fill="' + TXT + '">0</tspan></text></g>');
        s.push('<text x="1180" y="586" text-anchor="end" font-size="22" fill="' + TXT + '"><tspan id="c-odo">0</tspan><tspan fill="' + DIM + '"> ' + k.u.dist + '</tspan></text>');
        s.push('</g>');

        // barras verticais: combustivel (esq.) e temperatura (dir.)
        s.push(k.bar({ id: 'fuelBar', x: 668, y: 160, w: 14, h: 380, rx: 7, bg: '#1a2230', color: GREEN, vertical: true }));
        s.push(k.icon('fuel', 675, 570, DIM, null, 0.55));
        s.push(k.bar({ id: 'tempBar', x: 1238, y: 160, w: 14, h: 380, rx: 7, bg: '#1a2230', color: '#9fc8ff', vertical: true }));
        s.push(k.icon('water', 1245, 572, DIM, null, 0.55));

        // ---- luzes-espia ----
        s.push(k.tt('blinkerL', 740, 60, GREEN, 'c-blinkL', 0.85));
        s.push(k.tt('blinkerR', 1180, 60, GREEN, 'c-blinkR', 0.85));
        [['parking', 'c-park', GREEN], ['lowBeam', 'c-low', GREEN], ['highBeam', 'c-high', '#3f7dff'], ['hazard', 'c-hazard', RED],
            ['beacon', 'c-beacon', AMBER], ['cruise', 'c-cruiseOn', GREEN], ['fuel', 'c-fuelWarn', AMBER]].forEach(function (r, i) {
            s.push(k.tt(r[0], 810 + i * 50, 60, r[2], r[1], 0.75, 'dim'));
        });
        [['parkBrake', 'c-pbrake', RED], ['brakeWarn', 'c-air', RED], ['oil', 'c-oil', RED], ['water', 'c-water', RED], ['battery', 'c-batt', RED]].forEach(function (r, i) {
            s.push(k.tt(r[0], 230 + i * 75, 680, r[2], r[1], 0.8));
        });
        s.push(k.tt('retarder', 1460, 680, '#fff', 'c-ret', 0.85));
        s.push(k.tt('motorBrake', 1540, 680, '#fff', 'c-mbrake', 0.85));
        s.push('<g id="c-limit" class="tt" transform="translate(1780,90)"><circle r="40" fill="#fff" stroke="#e1251b" stroke-width="9"/>' +
            k.text(0, 13, '--', { id: 'c-limitVal', size: 36, anchor: 'middle', fill: '#111', weight: 700 }) + '</g>');
        return s.join('');
    };

    var render = function (k, data) {
        var t = data.truck || {};
        k.setDial('rpm', t.engineRpm);
        k.setDial('spd', k.speed(t));
        k.setText('rpmVal', Math.round((t.engineRpm || 0) / 10) * 10);
        k.setText('cruiseBig', t.cruiseControlOn ? Math.round((t.cruiseControlSpeed || 0) * k.kv) + ' ' + k.u.speed : '');
        k.setBar('fuelBar', k.fuelFrac(t));
        k.setAttr('fuelBar', 'fill', t.fuelWarningOn ? AMBER : GREEN);
        k.setBar('tempBar', ((t.waterTemperature || 0) - 40) / 80);
        k.setAttr('tempBar', 'fill', t.waterTemperatureWarningOn ? RED : '#9fc8ff');
        k.updateCommon(data);
    };

    Cluster.create({ width: 1920, height: 720, build: build, render: render });
})();
