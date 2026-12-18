// Łatka do statycznej strony Structurizr: przyciski zoomu, kółko i gest szczypania.
(function () {
    function ready(fn) {
        if (window.structurizr && structurizr.diagram && document.getElementById('diagram')) {
            fn();
        } else {
            setTimeout(function () { ready(fn); }, 200);
        }
    }

    ready(function () {
        var diagram = document.getElementById('diagram');

        // Przyciski w prawym dolnym rogu.
        var style = document.createElement('style');
        style.textContent =
            '#plomba-zoom{position:fixed;right:16px;bottom:16px;z-index:2000;display:flex;gap:6px}' +
            '#plomba-zoom button{min-width:40px;height:40px;border-radius:8px;border:1px solid #888;' +
            'background:rgba(255,255,255,.92);color:#222;font:600 18px system-ui;cursor:pointer;padding:0 10px}' +
            '#plomba-zoom button.txt{font-size:13px}' +
            '#plomba-zoom button:hover{background:#fff}';
        document.head.appendChild(style);

        var bar = document.createElement('div');
        bar.id = 'plomba-zoom';
        [
            ['\u2212', 'Oddal (-)', function () { structurizr.diagram.zoomOut(); }, ''],
            ['+', 'Przybli\u017c (+)', function () { structurizr.diagram.zoomIn(); }, ''],
            ['Dopasuj', 'Ca\u0142y diagram (c)', function () { structurizr.diagram.zoomFitContent(); }, 'txt']
        ].forEach(function (b) {
            var btn = document.createElement('button');
            btn.textContent = b[0];
            btn.title = b[1];
            btn.className = b[3];
            btn.addEventListener('click', b[2]);
            bar.appendChild(btn);
        });
        document.body.appendChild(bar);

        // Ctrl/Cmd + kółko oraz szczypanie na gładziku (Chrome, Firefox, Edge).
        // Zastępuje oryginalną obsługę, która w Firefoksie tylko oddalała.
        var acc = 0;
        diagram.addEventListener('wheel', function (e) {
            if (!(e.ctrlKey || e.metaKey)) {
                return;
            }
            e.preventDefault();
            e.stopPropagation();
            acc += e.deltaY;
            if (acc <= -40) {
                structurizr.diagram.zoomIn(e);
                acc = 0;
            } else if (acc >= 40) {
                structurizr.diagram.zoomOut(e);
                acc = 0;
            }
        }, { capture: true, passive: false });

        // Szczypanie w Safari.
        var lastScale = 1;
        diagram.addEventListener('gesturestart', function (e) {
            e.preventDefault();
            lastScale = 1;
        });
        diagram.addEventListener('gesturechange', function (e) {
            e.preventDefault();
            if (e.scale / lastScale > 1.1) {
                structurizr.diagram.zoomIn(e);
                lastScale = e.scale;
            } else if (e.scale / lastScale < 0.9) {
                structurizr.diagram.zoomOut(e);
                lastScale = e.scale;
            }
        });
    });
})();
