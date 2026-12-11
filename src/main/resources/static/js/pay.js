// Удобство ввода карты: пробелы в номере и слэш в сроке действия.
(function () {
    var num = document.getElementById('cardNumber');
    var exp = document.getElementById('expiry');
    if (num) num.addEventListener('input', function () {
        var d = num.value.replace(/\D/g, '').slice(0, 16);
        num.value = d.replace(/(.{4})/g, '$1 ').trim();
    });
    if (exp) exp.addEventListener('input', function () {
        var d = exp.value.replace(/\D/g, '').slice(0, 4);
        exp.value = d.length > 2 ? d.slice(0, 2) + '/' + d.slice(2) : d;
    });
})();
