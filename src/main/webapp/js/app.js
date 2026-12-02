// Small progressive enhancements. The site works without JavaScript; this only adds comfort.
(function () {
  // 1. Ask before dangerous actions: <form data-confirm="Are you sure?">
  document.addEventListener('submit', function (e) {
    var msg = e.target.getAttribute && e.target.getAttribute('data-confirm');
    if (msg && !window.confirm(msg)) e.preventDefault();
  });

  // 2. Live timer: <div id="clock" data-start="epoch-millis">
  var clock = document.getElementById('clock');
  if (clock) {
    var start = parseInt(clock.getAttribute('data-start'), 10);
    var pad = function (n) { return (n < 10 ? '0' : '') + n; };
    var tick = function () {
      var s = Math.max(0, Math.floor((Date.now() - start) / 1000));
      clock.textContent = pad(Math.floor(s / 3600)) + ':' + pad(Math.floor(s % 3600 / 60)) + ':' + pad(s % 60);
    };
    tick();
    setInterval(tick, 1000);
  }
})();
