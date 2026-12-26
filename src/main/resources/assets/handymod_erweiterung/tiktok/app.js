/*
 * Läuft in TikToks Webseite, bevor sie selbst startet. Baut die PC-Ansicht zum Handyformat um und verbindet sie mit der
 * TikTok-App der HandyMod: Die Seite meldet, was unter der Maus liegt, die App schickt Befehle („nächstes Video“).
 * Liest keine Passwörter und keine Cookies.
 */
(function () {
  'use strict';
  if (window.top !== window || window.__handyTikTok) return;
  // Nur auf TikTok selbst, nicht auf fremden Seiten (z. B. bei „Weiter mit …“)
  if (!/(^|\.)tiktok\.com$/.test(location.hostname) && location.host !== window.__handyHost) return;

  // Nachrichten an die App: Diese Adresse fängt die HandyMod ab, die Anfrage verlässt den PC nicht
  var holen = window.fetch.bind(window);
  function melde(o) {
    holen('__HANDY_POST__?' + encodeURIComponent(JSON.stringify(o)), { cache: 'no-store', credentials: 'omit' }).catch(function () { });
  }

  // MP4/H.264 wandelt die HandyMod um; Media Source bleibt ehrlich auf „nein“, damit TikTok ganze Dateien lädt
  try {
    var alt = HTMLMediaElement.prototype.canPlayType;
    HTMLMediaElement.prototype.canPlayType = function (t) {
      var r = alt.call(this, t);
      return !r && /^(video|audio)\/(mp4|quicktime|x-m4v)/i.test(t || '') ? 'probably' : r;
    };
    window.__handyShim = 1;
  } catch (e) { /* Seite läuft auch so */ }

  function q(s, w) { return (w || document).querySelector(s); }

  // ---------------------------------------------------------------- Ton: Lautstärke des Handys, und Stille, sobald die App zu ist
  var P = HTMLMediaElement.prototype;
  var V = Object.getOwnPropertyDescriptor(P, 'volume'), M = Object.getOwnPropertyDescriptor(P, 'muted'), starten = P.play, halten = P.pause;
  var laut = window.__handyLaut >= 0 ? +window.__handyLaut : 1; // 0 bis 1
  var weg = false;                 // App nicht offen: nichts darf spielen
  var wLaut = new WeakMap(), wStumm = new WeakMap(); // was die Seite eingestellt hat
  var bekannt = new Set();         // alles, was je gespielt hat, auch ohne Platz auf der Seite
  var wartend = [];                // play() während die App zu ist: erst beim Zurückkommen
  var FEED = 'article[data-e2e="recommend-list-item-container"],[data-e2e="feed-video"],[data-e2e="anchoring-player-column"],[data-e2e="browse-video"]';

  /** Im Feed entscheidet allein der Regler des Handys. Vorschauen in Listen bleiben stumm, wenn TikTok das so will. */
  function regiert(e) {
    if (navigator.userActivation && !navigator.userActivation.hasBeenActive) return false; // sonst hält Chromium das Video an
    return !!e.closest(FEED) || /\/(video|live)(\/|$)/.test(location.pathname);
  }
  function anwenden(e) {
    try {
      V.set.call(e, Math.max(0, Math.min(1, (wLaut.has(e) ? wLaut.get(e) : 1) * laut)));
      if (!wStumm.has(e)) wStumm.set(e, M.get.call(e));
      var s = weg || laut <= 0 || (wStumm.get(e) && !regiert(e));
      if (M.get.call(e) !== s) M.set.call(e, s);
    } catch (x) { /* egal */ }
  }
  function alle(f) {
    [].forEach.call(document.querySelectorAll('video,audio'), function (e) { bekannt.add(e); });
    bekannt.forEach(function (e) { f(e); if (!e.isConnected && e.paused) bekannt.delete(e); });
  }
  Object.defineProperty(P, 'volume', {
    configurable: true, enumerable: true,
    get: function () { return wLaut.has(this) ? wLaut.get(this) : 1; }, // die Seite merkt nichts vom Regler des Handys
    set: function (v) {
      v = +v;
      if (!(v >= 0 && v <= 1)) { V.set.call(this, v); return; } // wirft den üblichen Fehler
      wLaut.set(this, v);
      anwenden(this);
    }
  });
  Object.defineProperty(P, 'muted', {
    configurable: true, enumerable: true,
    get: function () { return wStumm.has(this) ? wStumm.get(this) : M.get.call(this); },
    set: function (v) { wStumm.set(this, !!v); anwenden(this); }
  });
  P.play = function () {
    var e = this;
    bekannt.add(e);
    anwenden(e);
    if (!weg) return starten.call(e);
    return new Promise(function (ja, nein) { wartend.push({ e: e, ja: ja, nein: nein }); });
  };
  ['play', 'playing', 'loadedmetadata', 'volumechange'].forEach(function (n) {
    document.addEventListener(n, function (ev) {
      var e = ev.target;
      if (!(e instanceof HTMLMediaElement)) return;
      bekannt.add(e);
      if (n !== 'volumechange') anwenden(e);
      if (weg && !e.paused) halten.call(e); // z. B. autoplay im HTML
    }, true);
  });
  function hoerbar(e) { return !e.paused && !e.ended && !M.get.call(e) && V.get.call(e) > 0; }
  function sichtbar(e) { if (!e) return false; var r = e.getBoundingClientRect(); return r.width > 0 && r.height > 0; }

  // ---------------------------------------------------------------- Aussehen
  var stil = null;
  function aussehen() {
    if (stil || !window.__handyCss) return;
    try {
      stil = new CSSStyleSheet();
      stil.replaceSync(window.__handyCss);
      document.adoptedStyleSheets = document.adoptedStyleSheets.concat(stil);
    } catch (e) { stil = null; }
  }

  // ---------------------------------------------------------------- Was liegt unter der Maus?
  var ROH = '[id*="captcha" i],[class*="captcha" i],[class*="secsdk" i],[role="slider"],input[type="range"],iframe,'
    + '[data-e2e="anchoring-progress-bar"],[class*="DivSeekBar"],[class*="DivVideoProgress"],[class*="DivProgressBar"]';
  var VIDEO = '[data-e2e="feed-video"],[data-e2e="anchoring-player-column"],[data-e2e="anchoring-chrome-host"],[data-e2e="browse-video"],'
    + 'article[data-e2e="recommend-list-item-container"],[class*="DivVideoContainer"],[class*="DivVideoPlayerContainer"]';
  var KNOPF = 'button,a,[role="button"],[data-e2e$="-icon"],[data-e2e="multiline-text-content"]';
  var DIALOG = '[role="dialog"],[id*="login-modal"],[class*="DivModalContainer"]';

  function rollbar(e) {
    for (; e && e !== document.body; e = e.parentElement) {
      if (e.scrollHeight > e.clientHeight + 4) {
        var o = getComputedStyle(e).overflowY;
        if (o === 'auto' || o === 'scroll') return e;
      }
    }
    return null;
  }

  function art(e) {
    if (!e || !e.closest) return 'liste';
    if (e.closest(ROH)) return 'roh';
    if (e.closest(DIALOG)) return 'liste';
    var v = e.closest(VIDEO);
    if (v) {
      var r = rollbar(e); // z. B. aufgeklappte Beschreibung oder Kommentare über dem Video
      if (r && v.contains(r) && r !== v && !r.querySelector('video')) return 'liste';
      return e.closest(KNOPF) ? 'knopf' : 'video';
    }
    return 'liste';
  }

  function schreibfeld(e) {
    return !!e && (e.isContentEditable || e.tagName === 'TEXTAREA'
      || (e.tagName === 'INPUT' && !/^(button|submit|checkbox|radio|range|file|image|reset|color)$/i.test(e.type)));
  }

  // ---------------------------------------------------------------- Zustand melden (nur bei Änderung)
  var letzter = '';
  var unterMaus = 'liste';
  function bereich() {
    var p = location.pathname;
    if (/^\/login|^\/signup/.test(p)) return 'anmelden';
    if (p === '/' || /^\/(foryou|[a-z]{2}(-[A-Z]{2})?\/?$)/.test(p)) return 'start';
    if (/^\/following/.test(p)) return 'folge';
    if (/^\/(explore|search|tag|music|discover|topics)/.test(p)) return 'entdecken';
    if (/^\/messages/.test(p)) return 'postfach';
    if (/^\/@[^/]+\/?$/.test(p)) return 'profil';
    if (/^\/(tiktokstudio|upload|creator)/.test(p)) return 'hochladen';
    return 'andere';
  }
  // „Weiter mit Google/Facebook/Apple“ braucht ein zweites Fenster, das es hier nicht gibt – tote Knöpfe ausblenden.
  // Jedes Mal neu nachsehen: TikTok benutzt dieselben Knöpfe beim Wechsel der Ansicht mit anderem Text wieder.
  function toteKnoepfe() {
    [].forEach.call(document.querySelectorAll('[data-e2e="channel-item"]'), function (e) {
      var tot = /\b(facebook|google|apple|line|kakao|kakaotalk|twitter|instagram)\b/i.test(e.textContent);
      if (tot !== e.hasAttribute('data-handy-weg')) { if (tot) e.setAttribute('data-handy-weg', ''); else e.removeAttribute('data-handy-weg'); }
    });
  }
  // Auf der Anmeldeseite klebt TikToks Kopfzeile ganz oben, dort sitzen Uhr und Kamera des Handys
  function kopfzeile() {
    if (bereich() !== 'anmelden') return;
    [].forEach.call(document.querySelectorAll('header,#app > div,#app > div > div'), function (e) {
      if (e.hasAttribute('data-handy-kopf')) return;
      var r = e.getBoundingClientRect(), p = getComputedStyle(e).position;
      if ((p === 'fixed' || p === 'sticky' || p === 'absolute') && r.top <= 1 && r.height > 20 && r.height < 110 && r.width > innerWidth * 0.8) e.setAttribute('data-handy-kopf', '');
    });
  }

  // TikToks eigene Leiste links verschiebt sonst das Bild, unten ist schon die des Handys. Erkannt wird sie am Aufbau (schmal, enthält
  // die Menüpunkte, aber nicht den Inhalt), weil sich die Klassennamen der Seite oft ändern. Unsichtbar lässt sie sich weiter bedienen.
  function leisteWeg() {
    var e = q('[data-e2e="nav-foryou"]') || q('[data-e2e="nav-explore"]') || q('[data-e2e="nav-profile"]'), rand = null;
    if (!e || e.closest('[data-handy-weg]')) return;
    for (var p = e; p && p !== document.body && p.id !== 'app'; p = p.parentElement) {
      if (q('main,[id^="main-content"],video', p) || p.getBoundingClientRect().width > innerWidth * 0.45) break;
      rand = p;
    }
    if (rand) rand.setAttribute('data-handy-weg', '');
  }
  // Die Suche ist ein Teil der Leiste. Ist sie aufgeklappt, bleibt von der Leiste nur sie übrig.
  var suche = null;
  function sucheZeigen() {
    var l = q('[data-handy-weg]:has([data-e2e="nav-search"])'), e = l && q('[data-e2e="search-user-input"]', l);
    if (suche === e) return;
    [].forEach.call(document.querySelectorAll('[data-handy-suche],[data-handy-pfad],[data-handy-schublade],[data-handy-zu]'), function (x) {
      ['suche', 'pfad', 'schublade', 'zu'].forEach(function (n) { x.removeAttribute('data-handy-' + n); });
    });
    suche = e;
    if (!e) return;
    l.setAttribute('data-handy-suche', '');
    var lade = null;
    for (var p = e.parentElement; p && p !== l; p = p.parentElement) if (getComputedStyle(p).position === 'fixed' && !q('[data-e2e="nav-foryou"]', p)) lade = p;
    if (!lade) lade = e.closest('form') || e;
    lade.setAttribute('data-handy-schublade', '');
    for (var k = lade; k && k !== l; k = k.parentElement) {
      k.setAttribute('data-handy-pfad', '');
      [].forEach.call(k.parentElement.children, function (g) { if (g !== k) g.setAttribute('data-handy-zu', ''); });
    }
    e.focus();
    setTimeout(function () { if (suche === e) e.focus(); }, 350); // nach dem Aufklappen, vorher nimmt TikTok den Fokus wieder weg
  }
  // Knöpfe oben im Video: Ton regelt das Handy selbst, der Rest rückt unter dessen Kopfzeile. Beschreibung nicht unter die Knöpfe rechts.
  function videoKnoepfe() {
    [].forEach.call(document.querySelectorAll('article [data-e2e="more-menu-icon"]:not([data-handy])'), function (m) {
      m.setAttribute('data-handy', '1');
      for (var p = m.parentElement, i = 0; p && i < 6 && p.tagName !== 'ARTICLE'; p = p.parentElement, i++) {
        var ton = [].filter.call(p.querySelectorAll('button'), function (b) { return b !== m && !b.contains(m) && !m.contains(b); });
        if (!ton.length) continue;
        p.setAttribute('data-handy-oben', '');
        [].forEach.call(p.children, function (k) { if (ton.length === 1 && !ton[0].dataset.e2e && k.contains(ton[0])) k.setAttribute('data-handy-weg', ''); });
        break;
      }
    });
    [].forEach.call(document.querySelectorAll('article [data-e2e="video-desc"]:not([data-handy])'), function (d) {
      d.setAttribute('data-handy', '1');
      var a = d.closest('article'), breit = a.getBoundingClientRect().width, w = null;
      for (var p = d.parentElement; p && p !== a && !q('video', p); p = p.parentElement) {
        if (p.getBoundingClientRect().width >= breit * 0.8 && !q('[data-e2e="more-menu-icon"],[data-e2e="like-icon"]', p)) { w = p; break; }
      }
      if (w) w.setAttribute('data-handy-text', '');
    });
  }

  function zustand() {
    aussehen();
    leisteWeg();
    sucheZeigen();
    videoKnoepfe();
    toteKnoepfe();
    kopfzeile();
    alle(anwenden);
    var b = bereich();
    var vollbild = !!q('[data-e2e="anchoring-player-column"],[data-e2e="browse-video"],article[data-e2e="recommend-list-item-container"]');
    if (document.body) document.body.classList.toggle('handy-seite', !vollbild && b !== 'hochladen');
    var lauf = aktivesVideo();
    var gast = !!q('[data-e2e="top-login-button"],#header-login-button,#top-right-login-button');
    var unten = document.elementFromPoint(innerWidth / 2, innerHeight - 50); // das Cookie-Fenster steckt in einem eigenen Element
    var o = {
      t: 'zustand', art: unterMaus, bereich: b, video: vollbild, tippt: schreibfeld(document.activeElement),
      gast: gast, da: !!q('#app') && (vollbild || gast || !!q('[data-e2e="nav-profile"]') || b === 'anmelden'),
      dialog: [].some.call(document.querySelectorAll('[role="dialog"],[data-e2e="login-modal"],[id*="captcha" i]'), sichtbar),
      ton: [].some.call(document.querySelectorAll('video,audio'), hoerbar), stumm: !!lauf && !lauf.paused && M.get.call(lauf),
      qr: [].some.call(document.querySelectorAll('[data-e2e="channel-item"]'), function (e) { return /\bqr\b/i.test(e.textContent) && sichtbar(e); }),
      cookies: !!unten && !!unten.closest('tiktok-cookie-banner,[class*="cookie-banner"]')
    };
    var s = JSON.stringify(o);
    if (s !== letzter) { letzter = s; melde(o); }
  }

  function maus(ev) {
    var a = art(ev.target);
    if (a !== unterMaus) { unterMaus = a; zustand(); }
  }
  window.addEventListener('mousemove', maus, true);
  window.addEventListener('mouseover', maus, true);
  window.addEventListener('focusin', function () { zustand(); }, true);
  window.addEventListener('focusout', function () { setTimeout(zustand, 0); }, true);
  // Spulen: Die App lässt die Umwandlung dann mit voller Kraft laufen
  document.addEventListener('seeking', function (ev) {
    if (ev.target && ev.target.currentTime > 1) melde({ t: 'spulen', src: String(ev.target.currentSrc || '') });
  }, true);
  // Reißt ein Video mittendrin ab (Leitung weg, neu umgewandelt), an derselben Stelle neu laden – höchstens zweimal
  document.addEventListener('error', function (ev) {
    var v = ev.target;
    if (!(v instanceof HTMLMediaElement) || !v.error || (v.error.code !== 2 && v.error.code !== 3) || !/^https?:/.test(v.currentSrc)) return;
    if (v.handyVon !== v.currentSrc) { v.handyVon = v.currentSrc; v.handyMal = 0; }
    if (v.handyMal++ >= 2) return;
    ev.stopImmediatePropagation();
    var stelle = v.currentTime, lief = !v.paused;
    v.load();
    if (stelle > 1) v.addEventListener('loadedmetadata', function () { v.currentTime = stelle; }, { once: true });
    if (lief) v.play().catch(function () { });
  }, true);
  setInterval(zustand, 400);

  // Neue Tabs gibt es im Handy nicht: TikTok-Seiten hier öffnen, fremde im Browser des Handys
  document.addEventListener('click', function (ev) {
    var a = ev.target && ev.target.closest && ev.target.closest('a[target="_blank"][href]');
    if (!a || !/^https?:$/.test(a.protocol)) return;
    if (/(^|\.)tiktok\.com$/.test(a.hostname) && !/^\/link\//.test(a.pathname)) { a.removeAttribute('target'); return; }
    ev.preventDefault();
    if (ev.isTrusted) melde({ t: 'extern', url: a.href });
  }, true);

  // ---------------------------------------------------------------- Befehle aus der App
  function druecke(sel) {
    var e = q(sel);
    if (!e) return false;
    (e.closest('a,button,[role="button"]') || q('a,button', e) || e).click();
    return true;
  }
  function aktivesVideo() {
    var v = [].slice.call(document.querySelectorAll('video')), best = null, flaeche = 0;
    v.forEach(function (e) {
      var r = e.getBoundingClientRect();
      var f = Math.max(0, Math.min(r.right, innerWidth) - Math.max(r.left, 0)) * Math.max(0, Math.min(r.bottom, innerHeight) - Math.max(r.top, 0));
      if (f > flaeche) { flaeche = f; best = e; }
    });
    return best;
  }
  var pausiert = null;
  window.__handyTikTok = {
    weiter: function (richtung) {
      if (richtung > 0 ? druecke('[data-e2e="feed-navigation-next"],[data-e2e="arrow-right"]')
        : druecke('[data-e2e="feed-navigation-prev"],[data-e2e="arrow-left"]')) return;
      var k = richtung > 0 ? 'ArrowDown' : 'ArrowUp', c = richtung > 0 ? 40 : 38;
      document.dispatchEvent(new KeyboardEvent('keydown', { key: k, code: k, keyCode: c, which: c, bubbles: true }));
    },
    gefaellt: function () {
      var e = q('[data-e2e="like-icon"],[data-e2e="browse-like-icon"]');
      var k = e && (e.closest('button') || q('button', e) || e);
      // nur geben, nie wegnehmen
      if (k && k.getAttribute('aria-pressed') !== 'true' && e.getAttribute('aria-pressed') !== 'true') k.click();
    },
    gehe: function (ziel) {
      var n = { start: 'nav-foryou', folge: 'nav-following', entdecken: 'nav-explore', postfach: 'nav-messages', profil: 'nav-profile' }[ziel];
      if (n && druecke('[data-e2e="' + n + '"]')) return;
      if (ziel === 'suche' && druecke('[data-e2e="nav-search"]')) return;
      var u = { hochladen: '/tiktokstudio/upload?from=webapp', start: '/foryou', folge: '/following', entdecken: '/explore', postfach: '/messages', profil: '/profile', suche: '/search' }[ziel];
      if (u) location.href = u;
    },
    pausieren: function () { var v = aktivesVideo(); if (v) { if (v.paused) v.play().catch(function () { }); else v.pause(); } },
    /** App zu: alles anhalten und stumm, und nichts darf von selbst wieder anfangen. */
    pause: function () {
      if (!weg) { var v = aktivesVideo(); pausiert = v && !v.paused ? v : null; }
      weg = true;
      alle(function (e) { anwenden(e); halten.call(e); });
    },
    spiel: function () {
      weg = false;
      alle(anwenden);
      var v = aktivesVideo(), l = wartend;
      wartend = [];
      l.forEach(function (w) {
        if (w.e.isConnected && w.e === v) starten.call(w.e).then(w.ja, w.nein);
        else w.nein(new DOMException('', 'AbortError'));
      });
      if (pausiert && pausiert.isConnected && pausiert.paused) starten.call(pausiert).catch(function () { });
      pausiert = null;
    },
    laut: function (v) { laut = v; alle(anwenden); zustand(); }
  };
  melde({ t: 'start' });
  // Die Leiste soll gar nicht erst aufblitzen: beim Laden bei jeder Änderung nachsehen, später reicht der Takt von oben
  var geplant = false;
  var frueh = new MutationObserver(function () {
    if (geplant) return;
    geplant = true;
    requestAnimationFrame(function () { geplant = false; aussehen(); leisteWeg(); videoKnoepfe(); });
  });
  frueh.observe(document, { childList: true, subtree: true });
  setTimeout(function () { frueh.disconnect(); }, 20000);
  // Die ersten Videos stehen schon im HTML – sofort Bescheid geben, damit ihr Anfang bereitliegt, wenn TikTok sie braucht
  var daten = new MutationObserver(function () {
    var e = document.getElementById('__UNIVERSAL_DATA_FOR_REHYDRATION__');
    if (e && (e.nextSibling || document.readyState !== 'loading')) { daten.disconnect(); melde({ t: 'daten' }); }
  });
  daten.observe(document, { childList: true, subtree: true });
})();
