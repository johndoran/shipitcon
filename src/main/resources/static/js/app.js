// Asks before any form marked data-confirm is sent (deletes, marking badges printed).
// Without script the form posts straight away.
document.addEventListener('submit', function (event) {
    var form = event.target;
    var message = form.getAttribute && form.getAttribute('data-confirm');
    if (message && !window.confirm(message)) {
        event.preventDefault();
    }
});
