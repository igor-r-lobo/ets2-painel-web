(function () {
    var TXT = '#f2f4f7', DIM = '#8a94a0', ACC = '#7c5cff', GREEN = '#3bd67f', RED = '#ff4433', BLUE = '#4d8dff';

    var build = function (k) {
        var s = [];
        s.push('<rect width="1920" height="720" rx="40" fill="#101318" stroke="#232a33" stroke-width="3"/>');

        s.push('<circle cx="480" cy="380" r="300" fill="#0a0c10" stroke="#262d36" stroke-width="6"/>');
        s.push('<g class="lit">' + k.dial({
            id: 'spd', cx: 480, cy: 380, r: 280, min: 0, max: k.mph ? 90 : 140, a0: -135, a1: 135,
            major: 10, minor: 5, label: k.mph ? 10 : 20, labelSize: 40,
            majorColor: TXT, minorColor: '#555f6b', labelColor: TXT,
            needle: { color: ACC, len: 260, tail: 40, w: 14, hub: 30, hubColor: '#1c2129', glow: true }
        }) + '</g>');
        s.push(k.text(480, 480, '0', { id: 'c-speedVal', size: 80, anchor: 'middle', fill: TXT, cls: 'lit' }));
        s.push(k.text(480, 520, k.u.speed, { size: 26, anchor: 'middle', fill: DIM }));

        s.push(k.text(1100, 250, 'N', { id: 'c-gearText', size: 150, fill: TXT, weight: 300 }));
        s.push('<text x="1100" y="340" font-size="36" fill="' + TXT + '"><tspan id="c-temp">--</tspan><tspan fill="' + DIM + '">' + k.u.temp + '</tspan></text>');
        s.push(k.text(1100, 400, '--:--', { id: 'c-clock', size: 36, fill: TXT }));

        s.push(k.icon('fuel', 1115, 470, DIM, null, 0.8));
        s.push(k.bar({ id: 'fuelBar', x: 1150, y: 460, w: 500, h: 20, rx: 10, bg: '#222932', color: ACC }));
        s.push(k.text(1700, 478, '--', { id: 'c-fuelPct', size: 28, fill: TXT }));

        s.push(k.warningLight('blinkerL', 1130, 580, GREEN, 'c-blinkL'));
        s.push(k.warningLight('lowBeam', 1210, 580, GREEN, 'c-low', 1, 'dim'));
        s.push(k.warningLight('highBeam', 1290, 580, BLUE, 'c-high', 1, 'dim'));
        s.push(k.warningLight('parkBrake', 1370, 580, RED, 'c-pbrake', 1, 'dim'));
        s.push(k.warningLight('hazard', 1450, 580, RED, 'c-hazard'));
        s.push(k.warningLight('blinkerR', 1530, 580, GREEN, 'c-blinkR'));

        s.push('<g class="cl-trip-reset"><rect x="1100" y="620" width="400" height="70" fill="transparent"/>' +
            '<text x="1110" y="670" font-size="32" fill="' + TXT + '"><tspan fill="' + DIM + '">T1 </tspan><tspan id="c-tripVal">0</tspan> ' + k.u.dist + '</text></g>');
        return s.join('');
    };

    var render = function (k, data) {
        var t = data.truck || {};
        k.setDial('spd', k.speed(t));
        k.setBar('fuelBar', k.fuelFrac(t));
        k.fillStandardTextsAndWarningLights(data);
    };

    Cluster.create({
        width: 1920,
        height: 720,
        forceMph: false,
        build: build,
        render: render
    });
})();
