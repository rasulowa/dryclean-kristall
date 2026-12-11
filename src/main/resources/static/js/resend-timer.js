// Таймер повторной отправки кода: кнопка неактивна, пока не истекут 30 секунд.
(function () {
    var btn = document.getElementById('resend-btn');
    if (!btn) return;
    var left = parseInt(btn.getAttribute('data-seconds'), 10) || 0;
    if (left <= 0) return;
    var timer = setInterval(function () {
        left--;
        if (left <= 0) {
            clearInterval(timer);
            btn.disabled = false;
            btn.textContent = 'Отправить код повторно';
        } else {
            btn.innerHTML = 'Отправить код повторно можно через <b>' + left + '</b> сек.';
        }
    }, 1000);
})();
