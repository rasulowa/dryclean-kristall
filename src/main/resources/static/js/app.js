/* Общие скрипты интерфейса: всплывающие уведомления, подтверждение действий, форма услуги. */
(function () {
    'use strict';

    // Подсветка активного пункта меню: выбирается ссылка с самым длинным подходящим адресом
    (function () {
        var path = window.location.pathname.replace(/\/+$/, '') || '/';
        var best = null, bestLen = -1;
        document.querySelectorAll('.main-nav > a').forEach(function (a) {
            var href = a.pathname.replace(/\/+$/, '') || '/';
            var match = href === path || (href !== '/' && path.indexOf(href + '/') === 0);
            if (match && href.length > bestLen) { best = a; bestLen = href.length; }
        });
        if (best) { best.classList.add('active'); best.setAttribute('aria-current', 'page'); }
    })();

    // Закрытие и автоскрытие уведомлений
    document.querySelectorAll('.toast').forEach(function (toast) {
        var close = function () {
            toast.classList.add('hide');
            setTimeout(function () { toast.remove(); }, 300);
        };
        var btn = toast.querySelector('.toast-close');
        if (btn) { btn.addEventListener('click', close); }
        setTimeout(close, toast.classList.contains('toast-error') ? 9000 : 5000);
    });

    // Подтверждение действий: <form data-confirm="Вопрос" data-confirm-ok="Удалить" data-danger="true">
    var dialog = null;
    function getDialog() {
        if (dialog) { return dialog; }
        dialog = document.createElement('dialog');
        dialog.className = 'confirm-dialog';
        dialog.innerHTML = '<form method="dialog" class="cd-body">'
            + '<div class="cd-icon" aria-hidden="true">!</div>'
            + '<h3>Подтверждение</h3><p class="cd-text"></p>'
            + '<div class="cd-actions">'
            + '<button type="submit" value="cancel" class="btn btn-ghost">Отмена</button>'
            + '<button type="submit" value="ok" class="btn cd-ok">Подтвердить</button>'
            + '</div></form>';
        dialog.addEventListener('click', function (e) { if (e.target === dialog) { dialog.close('cancel'); } });
        document.body.appendChild(dialog);
        return dialog;
    }
    document.querySelectorAll('form[data-confirm]').forEach(function (form) {
        form.addEventListener('submit', function (e) {
            if (form.getAttribute('data-confirmed') === '1') { return; }
            e.preventDefault();
            var question = form.getAttribute('data-confirm');
            var d = getDialog();
            if (typeof d.showModal !== 'function') {
                if (window.confirm(question)) { form.setAttribute('data-confirmed', '1'); form.submit(); }
                return;
            }
            d.querySelector('.cd-text').textContent = question;
            var ok = d.querySelector('.cd-ok');
            ok.textContent = form.getAttribute('data-confirm-ok') || 'Подтвердить';
            ok.className = 'btn cd-ok ' + (form.hasAttribute('data-danger') ? 'btn-danger-solid' : 'btn-primary');
            d.returnValue = '';
            var onClose = function () {
                d.removeEventListener('close', onClose);
                if (d.returnValue === 'ok') { form.setAttribute('data-confirmed', '1'); form.submit(); }
            };
            d.addEventListener('close', onClose);
            d.showModal();
        });
    });

    // Форма услуги: для индивидуальной услуги цена и срок не задаются
    var custom = document.getElementById('custom');
    if (custom) {
        var price = document.getElementById('price');
        var duration = document.getElementById('duration');
        var sync = function () {
            [price, duration].forEach(function (el) {
                if (!el) { return; }
                el.disabled = custom.checked;
                if (custom.checked) { el.value = ''; }
            });
        };
        custom.addEventListener('change', sync);
        sync();
    }
})();

// Потеря соединения: баннер и защита форм от отправки без интернета
(function () {
    'use strict';
    var banner = null;
    function show() {
        if (banner) return;
        banner = document.createElement('div');
        banner.className = 'offline-banner';
        banner.setAttribute('role', 'alert');
        banner.innerHTML = '<strong>Нет подключения к интернету.</strong> Проверьте соединение — данные не отправлены, форма сохранится на странице.';
        document.body.prepend(banner);
    }
    function hide() {
        if (!banner) return;
        banner.remove();
        banner = null;
    }
    window.addEventListener('offline', show);
    window.addEventListener('online', hide);
    if (navigator.onLine === false) show();

    document.addEventListener('submit', function (e) {
        if (navigator.onLine === false) {
            e.preventDefault();
            show();
        }
    }, true);
})();

// Выпадающий список фильтра и автоматическая отправка фильтров
(function () {
    'use strict';
    var open = null;
    function close() {
        if (!open) return;
        open.classList.remove('open');
        open.querySelector('.dd-btn').setAttribute('aria-expanded', 'false');
        open.querySelector('.dd-menu').hidden = true;
        open = null;
    }
    document.querySelectorAll('[data-dd]').forEach(function (dd) {
        var btn = dd.querySelector('.dd-btn');
        var menu = dd.querySelector('.dd-menu');
        var input = dd.querySelector('input[type=hidden]');
        var label = dd.querySelector('.dd-label');
        var items = Array.prototype.slice.call(menu.querySelectorAll('li'));
        items.forEach(function (li) { li.tabIndex = -1; });
        function toggle() {
            if (dd.classList.contains('open')) { close(); return; }
            close();
            dd.classList.add('open');
            btn.setAttribute('aria-expanded', 'true');
            menu.hidden = false;
            open = dd;
        }
        function choose(li) {
            input.value = li.getAttribute('data-value');
            label.textContent = li.getAttribute('data-label');
            items.forEach(function (x) { x.classList.toggle('selected', x === li); });
            close();
            var form = dd.closest('form');
            if (form && form.hasAttribute('data-autosubmit')) { form.submit(); }
        }
        btn.addEventListener('click', function (e) { e.stopPropagation(); toggle(); });
        items.forEach(function (li) { li.addEventListener('click', function () { choose(li); }); });
        dd.addEventListener('keydown', function (e) {
            var idx = items.indexOf(document.activeElement);
            if (e.key === 'ArrowDown' || e.key === 'ArrowUp') {
                e.preventDefault();
                if (!dd.classList.contains('open')) { toggle(); }
                idx = e.key === 'ArrowDown' ? Math.min(idx + 1, items.length - 1) : Math.max(idx - 1, 0);
                items[idx].focus();
            } else if (e.key === 'Enter' && idx >= 0) {
                e.preventDefault();
                choose(items[idx]);
            } else if (e.key === 'Escape') {
                close();
                btn.focus();
            }
        });
    });
    document.addEventListener('click', close);

    document.querySelectorAll('form[data-autosubmit] input[type=date]').forEach(function (inp) {
        inp.addEventListener('change', function () { inp.form.submit(); });
    });
})();

/* Собственный календарь для полей «С» и «По»: будущие даты недоступны, период не может быть перевёрнут */
(function () {
    var MONTHS = ['Январь', 'Февраль', 'Март', 'Апрель', 'Май', 'Июнь', 'Июль', 'Август', 'Сентябрь', 'Октябрь', 'Ноябрь', 'Декабрь'];
    var SHORT = ['янв', 'фев', 'мар', 'апр', 'май', 'июн', 'июл', 'авг', 'сен', 'окт', 'ноя', 'дек'];
    function iso(d) { return d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0'); }
    function parse(s) { var m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(s || ''); return m ? new Date(+m[1], +m[2] - 1, +m[3]) : null; }
    function fmt(s) { var d = parse(s); return d ? String(d.getDate()).padStart(2, '0') + '.' + String(d.getMonth() + 1).padStart(2, '0') + '.' + d.getFullYear() : ''; }
    var today = new Date(); today = new Date(today.getFullYear(), today.getMonth(), today.getDate());
    var openPicker = null;

    function closeAll() { if (openPicker) { openPicker.classList.remove('open'); openPicker = null; } }
    document.addEventListener('click', function (e) { if (!e.target.closest('.datebox')) { closeAll(); } });
    document.addEventListener('keydown', function (e) { if (e.key === 'Escape') { closeAll(); } });

    document.querySelectorAll('.datebox input[type=date]').forEach(function (inp) {
        var box = inp.closest('.datebox');
        var form = inp.form;
        var isFrom = inp.name === 'from';
        var other = form ? form.querySelector('[name=' + (isFrom ? 'to' : 'from') + ']') : null;
        var label = inp.getAttribute('aria-label') || '';
        inp.type = 'hidden';

        var btn = document.createElement('button');
        btn.type = 'button'; btn.className = 'datebox-btn'; btn.setAttribute('aria-label', label);
        box.appendChild(btn);
        var pop = document.createElement('div');
        pop.className = 'cal'; box.appendChild(pop);

        var view = parse(inp.value) || today;
        var mode = 'days';
        var year = view.getFullYear(), month = view.getMonth();

        function paintBtn() {
            btn.textContent = inp.value ? fmt(inp.value) : 'дд.мм.гггг';
            btn.classList.toggle('empty', !inp.value);
        }
        function limits() {
            var min = null, max = today, o = other ? parse(other.value) : null;
            if (o) { if (isFrom) { if (o < max) { max = o; } } else { min = o; } }
            return { min: min, max: max };
        }
        function set(v) {
            inp.value = v; paintBtn(); closeAll();
            if (form && form.hasAttribute('data-autosubmit')) { form.submit(); }
        }
        function render() {
            var lim = limits(), html = '';
            var canPrev, canNext;
            if (mode === 'days') {
                canNext = year < today.getFullYear() || (year === today.getFullYear() && month < today.getMonth());
                canPrev = true;
                html += '<div class="cal-head"><button type="button" class="cal-nav" data-a="prev" aria-label="Назад">‹</button>' +
                    '<button type="button" class="cal-title" data-a="months">' + MONTHS[month] + ' ' + year + '</button>' +
                    '<button type="button" class="cal-nav" data-a="next" aria-label="Вперёд"' + (canNext ? '' : ' disabled') + '>›</button></div>';
                html += '<div class="cal-week"><span>Пн</span><span>Вт</span><span>Ср</span><span>Чт</span><span>Пт</span><span>Сб</span><span>Вс</span></div><div class="cal-grid">';
                var first = new Date(year, month, 1), shift = (first.getDay() + 6) % 7;
                var start = new Date(year, month, 1 - shift), sel = parse(inp.value);
                for (var i = 0; i < 42; i++) {
                    var dt = new Date(start.getFullYear(), start.getMonth(), start.getDate() + i);
                    var cls = 'cal-day';
                    if (dt.getMonth() !== month) { cls += ' out'; }
                    if (+dt === +today) { cls += ' today'; }
                    if (sel && +dt === +sel) { cls += ' sel'; }
                    var other_ = other ? parse(other.value) : null;
                    if (other_ && +dt === +other_) { cls += ' edge'; }
                    var dis = dt > lim.max || (lim.min && dt < lim.min);
                    html += '<button type="button" class="' + cls + '" data-d="' + iso(dt) + '"' + (dis ? ' disabled' : '') + '>' + dt.getDate() + '</button>';
                }
                html += '</div>';
            } else {
                canNext = year < today.getFullYear();
                html += '<div class="cal-head"><button type="button" class="cal-nav" data-a="yprev" aria-label="Предыдущий год">‹</button>' +
                    '<span class="cal-title static">' + year + '</span>' +
                    '<button type="button" class="cal-nav" data-a="ynext" aria-label="Следующий год"' + (canNext ? '' : ' disabled') + '>›</button></div><div class="cal-months">';
                for (var m = 0; m < 12; m++) {
                    var dis2 = year > today.getFullYear() || (year === today.getFullYear() && m > today.getMonth());
                    html += '<button type="button" class="cal-month' + (m === month ? ' sel' : '') + '" data-m="' + m + '"' + (dis2 ? ' disabled' : '') + '>' + SHORT[m] + '</button>';
                }
                html += '</div>';
            }
            html += '<div class="cal-foot"><button type="button" data-a="clear">Очистить</button><button type="button" data-a="today">Сегодня</button></div>';
            pop.innerHTML = html;
        }
        pop.addEventListener('click', function (e) {
            e.stopPropagation();
            var t = e.target.closest('button'); if (!t || t.disabled) { return; }
            var a = t.getAttribute('data-a');
            if (t.hasAttribute('data-d')) { set(t.getAttribute('data-d')); return; }
            if (t.hasAttribute('data-m')) { month = +t.getAttribute('data-m'); mode = 'days'; render(); return; }
            if (a === 'prev') { month--; if (month < 0) { month = 11; year--; } }
            else if (a === 'next') { month++; if (month > 11) { month = 0; year++; } }
            else if (a === 'months') { mode = 'months'; }
            else if (a === 'yprev') { year--; }
            else if (a === 'ynext') { year++; }
            else if (a === 'clear') { set(''); return; }
            else if (a === 'today') {
                var l = limits(); var td = today;
                if (td > l.max) { td = l.max; } if (l.min && td < l.min) { td = l.min; }
                set(iso(td)); return;
            }
            render();
        });
        btn.addEventListener('click', function (e) {
            e.stopPropagation();
            if (pop.classList.contains('open')) { closeAll(); return; }
            closeAll();
            var v = parse(inp.value) || (limits().max < today ? limits().max : today);
            year = v.getFullYear(); month = v.getMonth(); mode = 'days'; render();
            pop.classList.add('open'); openPicker = pop;
        });
        paintBtn();
    });
})();
