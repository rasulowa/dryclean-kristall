/* Форма оформления заказа: динамические строки и расчёт через REST API (POST /api/orders/calculate). */
(function () {
    'use strict';

    var itemsBox = document.getElementById('items');
    var tpl = document.getElementById('row-template');
    var form = document.getElementById('order-form');
    if (!itemsBox || !tpl || !form) { return; }

    var addBtn = document.getElementById('add-row');
    var submitBtn = document.getElementById('submit-btn');
    var commentBlock = document.getElementById('comment-block');
    var comment = document.getElementById('comment');
    var timer = null;

    function csrfHeaders() {
        var token = document.querySelector('meta[name="_csrf"]');
        var header = document.querySelector('meta[name="_csrf_header"]');
        var h = { 'Content-Type': 'application/json' };
        if (token && header && token.content) { h[header.content] = token.content; }
        return h;
    }

    function money(v) { return Math.round(Number(v)).toLocaleString('ru-RU') + ' ₽'; }

    function addRow(serviceId) {
        var node = tpl.content.firstElementChild.cloneNode(true);
        var select = node.querySelector('.svc');
        if (serviceId) { select.value = String(serviceId); }
        select.addEventListener('change', refresh);
        node.querySelector('.qty').addEventListener('input', refresh);
        node.querySelector('.remove').addEventListener('click', function () {
            node.remove();
            refresh();
        });
        itemsBox.appendChild(node);
        refresh();
    }

    function collect() {
        var items = [];
        itemsBox.querySelectorAll('.item-row').forEach(function (row) {
            var id = row.querySelector('.svc').value;
            var qty = parseInt(row.querySelector('.qty').value, 10);
            if (id) { items.push({ serviceId: Number(id), quantity: isNaN(qty) ? 0 : qty }); }
        });
        return items;
    }

    function hasCustom() {
        var found = false;
        itemsBox.querySelectorAll('.svc').forEach(function (s) {
            var opt = s.options[s.selectedIndex];
            if (opt && opt.getAttribute('data-custom') === 'true') { found = true; }
        });
        return found;
    }

    function setVisible(id, visible) { document.getElementById(id).hidden = !visible; }

    function render(result) {
        var body = document.getElementById('calc-lines');
        body.innerHTML = '';
        result.lines.forEach(function (l) {
            var tr = document.createElement('tr');
            var name = document.createElement('td');
            name.textContent = l.serviceName + ' × ' + l.quantity;
            var sum = document.createElement('td');
            sum.className = 'num';
            sum.textContent = l.price !== null ? money(l.price) : 'по оценке';
            tr.appendChild(name);
            tr.appendChild(sum);
            body.appendChild(tr);
        });
        setVisible('calc-empty', false);
        setVisible('calc-table', true);
        setVisible('calc-total-row', true);
        setVisible('calc-days-row', true);
        document.getElementById('calc-total').textContent = Number(result.total) > 0 ? money(result.total) : 'уточняется';
        document.getElementById('calc-days').textContent = result.maxDuration !== null ? result.maxDuration + ' дн.' : 'уточняется';
        setVisible('calc-custom', result.hasCustom);
    }

    function showError(msg) {
        var el = document.getElementById('calc-error');
        el.textContent = msg || '';
        el.hidden = !msg;
    }

    function refresh() {
        var custom = hasCustom();
        commentBlock.hidden = !custom;
        comment.required = custom;
        var items = collect();
        var valid = items.length > 0 && items.every(function (i) { return i.quantity >= 1 && i.quantity <= 100; });
        submitBtn.disabled = !valid;
        if (items.length === 0) {
            setVisible('calc-empty', true);
            ['calc-table', 'calc-total-row', 'calc-days-row', 'calc-custom'].forEach(function (id) { setVisible(id, false); });
            showError('');
            return;
        }
        if (!valid) { showError('Количество изделий должно быть от 1 до 100.'); return; }
        clearTimeout(timer);
        timer = setTimeout(function () {
            fetch('/api/orders/calculate', {
                method: 'POST',
                credentials: 'same-origin',
                headers: csrfHeaders(),
                body: JSON.stringify({ items: items })
            }).then(function (r) {
                return r.json().then(function (data) { return { ok: r.ok, data: data }; });
            }).then(function (res) {
                if (res.ok) { showError(''); render(res.data); }
                else { showError(res.data.error || 'Не удалось выполнить расчёт.'); }
            }).catch(function () {
                showError('Нет связи с сервером. Повторите попытку.');
            });
        }, 150);
    }

    addBtn.addEventListener('click', function () { addRow(null); });

    // Перед отправкой нумеруем поля: items[0].serviceId, items[0].quantity ...
    form.addEventListener('submit', function (e) {
        var rows = itemsBox.querySelectorAll('.item-row');
        if (rows.length === 0) { e.preventDefault(); showError('Добавьте хотя бы одну услугу.'); return; }
        rows.forEach(function (row, i) {
            row.querySelector('.svc').name = 'items[' + i + '].serviceId';
            row.querySelector('.qty').name = 'items[' + i + '].quantity';
        });
    });

    // Услуга может быть выбрана заранее: /orders/new?service=ID
    var pre = new URLSearchParams(window.location.search).get('service');
    addRow(pre);
})();
