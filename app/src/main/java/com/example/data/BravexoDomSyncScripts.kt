package com.example.data

/**
 * JavaScript bridge scripts executed inside the authenticated https://bravexo.pl WebView.
 *
 * Extracts live data from 5 layered channels so charts and panel metrics always stay 100% synced:
 * 1. React Fiber tree (__reactFiber$ / __reactProps$) on the live telemetry chart component
 * 2. Next.js App Router hydration payloads (self.__next_f / __NEXT_DATA__)
 * 3. Intercepted fetch() / XMLHttpRequest JSON API payloads
 * 4. Universal SVG geometry (<path> curves/bars, <circle> points, <polyline>, <rect>) + axis ticks
 * 5. HTML5 <canvas> (Chart.js instance or pixel-column curve reconstruction)
 */
object BravexoDomSyncScripts {

    fun installLiveSyncHookJs(): String = """
        (function() {
          if (window.__bravexoLiveHookInstalled) return;
          window.__bravexoLiveHookInstalled = true;
          window.__bravexoApiPayloads = window.__bravexoApiPayloads || [];
          window.__bravexoLastSnapHash = '';

          function storeApiPayload(url, data) {
            if (!data || typeof data !== 'object') return;
            try {
              window.__bravexoApiPayloads.push({
                url: String(url || ''),
                data: data,
                ts: Date.now()
              });
              if (window.__bravexoApiPayloads.length > 40) {
                window.__bravexoApiPayloads.shift();
              }
            } catch (_) {}
          }

          var pushTimer = null;
          window.__bravexoSchedulePush = function(delayMs) {
            if (pushTimer) clearTimeout(pushTimer);
            pushTimer = setTimeout(function() {
              try {
                var bodyTxt = (document.body && document.body.innerText) || '';
                var isPanel = bodyTxt.includes('Wyloguj się') ||
                  bodyTxt.includes('Zalogowano jako:') ||
                  bodyTxt.includes('TELEMETRIA WZROSTU') ||
                  bodyTxt.includes('WIDOCZNOŚĆ (30 DNI)') ||
                  bodyTxt.includes('GROWTH TELEMETRY') ||
                  bodyTxt.includes('VISIBILITY (30 DAYS)');
                if (!isPanel) return;
                ${buildExtractSnapshotJs()}
                var serialized = JSON.stringify(window.__bravexoSnap || {});
                if (serialized && serialized !== window.__bravexoLastSnapHash) {
                  window.__bravexoLastSnapHash = serialized;
                  if (window.BravexoAndroid && window.BravexoAndroid.onLiveSnapshotPush) {
                    window.BravexoAndroid.onLiveSnapshotPush(serialized);
                  }
                }
              } catch (_) {}
            }, delayMs || 650);
          };

          if (typeof window.fetch === 'function') {
            var origFetch = window.fetch;
            window.fetch = function(input, init) {
              var reqUrl = (typeof input === 'string') ? input : ((input && input.url) || '');
              return origFetch.apply(this, arguments).then(function(resp) {
                try {
                  var ct = (resp.headers && resp.headers.get('content-type')) || '';
                  if (resp.ok && (ct.includes('application/json') || reqUrl.includes('/api/'))) {
                    resp.clone().json().then(function(json) {
                      storeApiPayload(reqUrl, json);
                      window.__bravexoSchedulePush(400);
                    }).catch(function() {});
                  }
                } catch (_) {}
                return resp;
              });
            };
          }

          try {
            var origOpen = XMLHttpRequest.prototype.open;
            var origSend = XMLHttpRequest.prototype.send;
            XMLHttpRequest.prototype.open = function(method, url) {
              this.__bravexoUrl = url;
              return origOpen.apply(this, arguments);
            };
            XMLHttpRequest.prototype.send = function() {
              this.addEventListener('load', function() {
                try {
                  var ct = this.getResponseHeader('content-type') || '';
                  if (this.status >= 200 && this.status < 300 && ct.includes('application/json') && this.responseText) {
                    var parsed = JSON.parse(this.responseText);
                    storeApiPayload(this.__bravexoUrl || '', parsed);
                    window.__bravexoSchedulePush(400);
                  }
                } catch (_) {}
              });
              return origSend.apply(this, arguments);
            };
          } catch (_) {}

          function attachObserver() {
            if (!document.body || window.__bravexoObserver) return;
            window.__bravexoObserver = new MutationObserver(function() {
              window.__bravexoSchedulePush(750);
            });
            window.__bravexoObserver.observe(document.body, {
              childList: true,
              subtree: true,
              characterData: true
            });
          }
          if (document.body) {
            attachObserver();
          } else {
            document.addEventListener('DOMContentLoaded', attachObserver);
          }
        })();
    """.trimIndent()

    fun buildExtractSnapshotJs(): String = """
        (function() {
          var text = (document.body && document.body.innerText) || '';
          var lines = text.split('\n').map(function(l) { return l.trim(); }).filter(Boolean);
          var navLabels = ['przegląd', 'wykresy', 'site speed', 'frazy', 'raporty', 'zlecenia', 'live', '4k', 'overview', 'charts', 'keywords', 'reports', 'tasks'];

          function isNavNoise(val) {
            if (!val) return true;
            return navLabels.indexOf(val.trim().toLowerCase()) >= 0;
          }

          function isVisibleEl(el) {
            if (!el) return false;
            try {
              var style = window.getComputedStyle(el);
              if (!style || style.display === 'none' || style.visibility === 'hidden' || parseFloat(style.opacity || '1') < 0.05) return false;
              var rect = el.getBoundingClientRect();
              return rect.width > 0 && rect.height > 0;
            } catch (_) {
              return false;
            }
          }

          function isScoreOrBrak(val) {
            if (!val || isNavNoise(val)) return false;
            var v = val.trim();
            return /^[\d\s.,]+(\s*\/\s*100)?%?$/.test(v) ||
                   /^(brak|none|n\/a|—|-|–|oczekuje)$/i.test(v) ||
                   /^[\d.,]+\s*(ms|s|k|m|tys\.?)$/i.test(v);
          }

          function parseNumberSafe(raw) {
            if (typeof raw === 'number' && !isNaN(raw)) return raw;
            if (raw === null || raw === undefined) return 0;
            var str = String(raw).trim();
            if (!str) return 0;
            var mult = 1;
            var low = str.toLowerCase();
            if (low.includes('tys') || /\d\s*k\b/.test(low)) mult = 1000;
            else if (/\d\s*m\b/.test(low)) mult = 1000000;
            var cleaned = str.replace(/\s+/g, '').replace(',', '.').replace(/[^0-9.-]/g, '');
            var n = parseFloat(cleaned);
            return isNaN(n) ? 0 : n * mult;
          }

          function valueAfter(labelPrefix, fallback, startIdx, validator) {
            var from = startIdx || 0;
            var needle = labelPrefix.toLowerCase();
            for (var i = from; i < lines.length - 1; i++) {
              if (lines[i].toLowerCase().includes(needle)) {
                var candidate = lines[i + 1];
                if (validator) {
                  if (validator(candidate)) return candidate;
                } else if (!isNavNoise(candidate)) {
                  return candidate;
                }
              }
            }
            return fallback;
          }

          function valueAfterExact(exactLabel, fallback, startIdx, validator) {
            var from = startIdx || 0;
            var needle = exactLabel.toLowerCase();
            for (var i = from; i < lines.length - 1; i++) {
              if (lines[i].toLowerCase() === needle) {
                var candidate = lines[i + 1];
                if (validator) {
                  if (validator(candidate)) return candidate;
                } else if (!isNavNoise(candidate)) {
                  return candidate;
                }
              }
            }
            return fallback;
          }

          // --- Unified Telemetry Array Converter & Scorer ---
          var bestTelemetry = [];
          var bestTelemetryScore = -1;

          function formatDateLabel(raw, idx) {
            if (raw === null || raw === undefined || raw === '') return 'D' + (idx + 1);
            var s = String(raw).trim();
            // Shorten ISO dates like 2026-12-04T00:00:00Z -> 04.12
            var isoMatch = s.match(/^(\d{4})-(\d{2})-(\d{2})/);
            if (isoMatch) return isoMatch[3] + '.' + isoMatch[2];
            if (s.length > 12) return s.slice(0, 10);
            return s;
          }

          function pickField(obj, names) {
            var objKeys = Object.keys(obj);
            for (var i = 0; i < names.length; i++) {
              var want = names[i];
              if (obj[want] !== undefined && obj[want] !== null) return obj[want];
              var matchKey = objKeys.find(function(k) { return k.toLowerCase() === want.toLowerCase(); });
              if (matchKey && obj[matchKey] !== undefined && obj[matchKey] !== null) return obj[matchKey];
            }
            for (var j = 0; j < names.length; j++) {
              var part = names[j].toLowerCase();
              if (part.length < 4) continue;
              var partialKey = objKeys.find(function(k) { return k.toLowerCase().includes(part); });
              if (partialKey && obj[partialKey] !== undefined && obj[partialKey] !== null) return obj[partialKey];
            }
            return undefined;
          }

          function considerTelemetryArray(arr) {
            if (!Array.isArray(arr) || arr.length < 1 || arr.length > 120) return;
            var first = arr[0];
            if (!first || typeof first !== 'object' || Array.isArray(first)) return;
            var keys = Object.keys(first).map(function(k) { return k.toLowerCase(); });

            var hasDateKey = keys.some(function(k) {
              return k === 'date' || k === 'day' || k === 'label' || k === 'period' || k === 'name' ||
                k === 'x' || k === 't' || k === 'data' || k === 'dzien' || k === 'daylabel' ||
                k === 'shortdate' || k.includes('date') || k.includes('dzien') || k.includes('day') ||
                k.includes('timestamp') || k.includes('created') || k.includes('recorded');
            });

            var hasMetricKey = keys.some(function(k) {
              return k.includes('impress') || k.includes('view') || k.includes('visib') ||
                k.includes('wyswietl') || k.includes('click') || k.includes('klik') ||
                k.includes('visit') || k.includes('traffic') || k.includes('organic') ||
                k.includes('lead') || k.includes('call') || k.includes('phone') ||
                k.includes('telefon') || k.includes('conver') || k.includes('ctr') ||
                k.includes('pos') || k === 'y' || k === 'val' || k === 'value';
            });

            if (!hasDateKey || !hasMetricKey) return;

            var converted = [];
            var nonZeroCount = 0;
            var richKeysCount = 0;

            for (var i = 0; i < arr.length; i++) {
              var item = arr[i];
              if (!item || typeof item !== 'object') continue;
              var rawLbl = pickField(item, ['date', 'dayLabel', 'shortDate', 'day', 'label', 'period', 'dzien', 'data', 'name', 'x', 'metricDate', 'recordedAt', 'createdAt', 'timestamp']);
              var rawImp = pickField(item, ['impressions', 'gscImpressions', 'searchImpressions', 'views', 'visibility', 'wyswietlenia', 'wyświetlenia', 'value', 'val', 'y']);
              var rawClk = pickField(item, ['clicks', 'gscClicks', 'organicClicks', 'klikniecia', 'kliknięcia', 'visits', 'traffic', 'sessions']);
              var rawCtr = pickField(item, ['ctr', 'ctrPercent', 'ctr_percent']);
              var rawPos = pickField(item, ['avgPosition', 'avg_position', 'position', 'averagePosition', 'pozycja', 'pos']);
              var rawLeads = pickField(item, ['leads', 'calls', 'phones', 'leady', 'telefony', 'conversions', 'konwersje', 'inquiries']);

              var imp = parseNumberSafe(rawImp);
              var clk = parseNumberSafe(rawClk);
              var ctrVal = rawCtr !== undefined ? parseNumberSafe(rawCtr) : (imp > 0 ? (clk * 100 / imp) : 0);
              if (ctrVal > 0 && ctrVal < 1 && rawCtr !== undefined && imp > 0 && (clk / imp) < 0.5) {
                // Convert decimal fraction 0.045 -> 4.5% when rawCtr is fractional
                if (Math.abs(ctrVal - (clk / imp)) < 0.03) ctrVal = ctrVal * 100;
              }
              var posVal = parseNumberSafe(rawPos);
              var leadVal = parseNumberSafe(rawLeads);

              if (imp > 0 || clk > 0 || leadVal > 0 || posVal > 0) nonZeroCount++;
              if (i === 0) {
                if (rawImp !== undefined) richKeysCount++;
                if (rawClk !== undefined) richKeysCount++;
                if (rawCtr !== undefined) richKeysCount++;
                if (rawPos !== undefined) richKeysCount++;
                if (rawLeads !== undefined) richKeysCount++;
              }

              converted.push({
                label: formatDateLabel(rawLbl, i),
                impressions: Math.round(imp * 10) / 10,
                clicks: Math.round(clk * 10) / 10,
                ctr: Math.round(ctrVal * 100) / 100,
                avgPosition: Math.round(posVal * 10) / 10,
                leads: Math.round(leadVal * 10) / 10
              });
            }

            if (converted.length === 0) return;
            var score = (nonZeroCount > 0 ? 1000 : 0) + richKeysCount * 100 + Math.min(converted.length, 40) * 5;
            if (score > bestTelemetryScore) {
              bestTelemetryScore = score;
              bestTelemetry = converted;
            }
          }

          function considerParallelSeriesObj(obj) {
            if (!obj || typeof obj !== 'object' || Array.isArray(obj)) return;
            var labels = obj.labels || obj.dates || obj.days || obj.categories || obj.xAxis;
            if (!Array.isArray(labels) || labels.length < 2 || labels.length > 120) return;

            var impArr = obj.impressions || obj.views || obj.visibility || obj.wyswietlenia;
            var clkArr = obj.clicks || obj.klikniecia || obj.visits;
            var ctrArr = obj.ctr || obj.ctrs;
            var posArr = obj.positions || obj.avgPosition || obj.position;
            var leadArr = obj.leads || obj.calls || obj.conversions;

            if (Array.isArray(obj.datasets)) {
              obj.datasets.forEach(function(ds) {
                if (!ds || !Array.isArray(ds.data)) return;
                var lbl = String(ds.label || ds.name || '').toLowerCase();
                if (lbl.includes('wyświetl') || lbl.includes('impress') || lbl.includes('widocz') || lbl.includes('view')) impArr = ds.data;
                else if (lbl.includes('klik') || lbl.includes('click') || lbl.includes('wejś')) clkArr = ds.data;
                else if (lbl.includes('ctr')) ctrArr = ds.data;
                else if (lbl.includes('poz') || lbl.includes('pos')) posArr = ds.data;
                else if (lbl.includes('lead') || lbl.includes('tel') || lbl.includes('konw')) leadArr = ds.data;
                else if (!impArr) impArr = ds.data;
              });
            }

            if (!Array.isArray(impArr) && !Array.isArray(clkArr) && !Array.isArray(leadArr)) return;
            var combined = [];
            var nonZero = 0;
            for (var i = 0; i < labels.length; i++) {
              var imp = Array.isArray(impArr) ? parseNumberSafe(impArr[i]) : 0;
              var clk = Array.isArray(clkArr) ? parseNumberSafe(clkArr[i]) : 0;
              var ctrVal = Array.isArray(ctrArr) ? parseNumberSafe(ctrArr[i]) : (imp > 0 ? (clk * 100 / imp) : 0);
              var posVal = Array.isArray(posArr) ? parseNumberSafe(posArr[i]) : 0;
              var leadVal = Array.isArray(leadArr) ? parseNumberSafe(leadArr[i]) : 0;
              if (imp > 0 || clk > 0 || leadVal > 0 || posVal > 0) nonZero++;
              combined.push({
                label: formatDateLabel(labels[i], i),
                impressions: imp,
                clicks: clk,
                ctr: Math.round(ctrVal * 100) / 100,
                avgPosition: Math.round(posVal * 10) / 10,
                leads: leadVal
              });
            }
            var score = (nonZero > 0 ? 950 : 0) + Math.min(combined.length, 40) * 5;
            if (score > bestTelemetryScore) {
              bestTelemetryScore = score;
              bestTelemetry = combined;
            }
          }

          var apiGbpStatus = '';
          var apiGbpEmail = '';
          var apiGbpBiz = '';
          var apiGbpLink = '';
          var apiPosts = [];
          var apiPriorities = [];
          var apiReports = [];
          var apiTasks = [];
          var visitedObjects = typeof WeakSet === 'function' ? new WeakSet() : null;

          function scanObjectDeep(obj, depth) {
            if (!obj || typeof obj !== 'object' || depth > 8) return;
            if (visitedObjects) {
              if (visitedObjects.has(obj)) return;
              visitedObjects.add(obj);
            }
            if (obj instanceof Node || obj === window) return;

            if (Array.isArray(obj)) {
              considerTelemetryArray(obj);
              for (var i = 0; i < Math.min(obj.length, 30); i++) {
                scanObjectDeep(obj[i], depth + 1);
              }
              return;
            }

            considerParallelSeriesObj(obj);

            var objKeys;
            try {
              objKeys = Object.keys(obj);
            } catch (_) {
              return;
            }

            for (var ki = 0; ki < Math.min(objKeys.length, 80); ki++) {
              var k = objKeys[ki];
              if (k.indexOf('__react') === 0 || k === 'children' || k === '_owner' || k === 'stateNode') continue;
              var low = k.toLowerCase();
              var v;
              try { v = obj[k]; } catch (_) { continue; }
              if (v === null || v === undefined) continue;

              if (low.includes('gbp') || low.includes('googlebusiness') || low.includes('google_business') || low.includes('manager')) {
                if (typeof v === 'boolean') {
                  if ((low.includes('grant') || low.includes('verif') || low.includes('connect') || low.includes('active') || low.includes('confirm') || low.includes('added') || low.includes('done') || low.includes('role')) && v === true) {
                    if (!apiGbpStatus) apiGbpStatus = 'GRANTED';
                  }
                } else if (typeof v === 'string') {
                  var vs = v.toLowerCase();
                  if (v.includes('@')) {
                    if (!apiGbpEmail) apiGbpEmail = v;
                  } else if (v.includes('google') || v.includes('maps') || v.includes('share.google')) {
                    if (!apiGbpLink) apiGbpLink = v;
                  } else if (low.includes('status') || low.includes('state')) {
                    if (vs.includes('grant') || vs.includes('verif') || vs.includes('active') || vs.includes('connect') || vs.includes('done') || vs.includes('ok') || vs.includes('nadana') || vs.includes('potwierdz')) {
                      apiGbpStatus = 'GRANTED';
                    } else if (vs.includes('pend') || vs.includes('wait') || vs.includes('notif') || vs.includes('oczek')) {
                      if (!apiGbpStatus) apiGbpStatus = 'PENDING_VERIFICATION';
                    } else if (vs.includes('req') || vs.includes('miss') || vs.includes('none')) {
                      if (!apiGbpStatus) apiGbpStatus = 'REQUIRED';
                    }
                  } else if (low.includes('name') && v.length > 1 && v.length < 80) {
                    if (!apiGbpBiz) apiGbpBiz = v;
                  }
                }
              }

              if (Array.isArray(v) && v.length > 0) {
                if ((low.includes('post') || low.includes('publicat') || low.includes('publikac')) && apiPosts.length === 0) {
                  apiPosts = v.slice(0, 12).map(function(p) {
                    if (typeof p === 'string') return p;
                    return [p.title || p.name || p.topic || '', p.date || p.scheduledAt || p.publishDate || ''].filter(Boolean).join(' · ');
                  }).filter(Boolean);
                }
                if ((low.includes('priorit') || low.includes('alert') || low.includes('optimiz')) && apiPriorities.length === 0) {
                  apiPriorities = v.slice(0, 12).map(function(p) {
                    if (typeof p === 'string') return p;
                    return [p.title || p.name || p.description || '', p.status || ''].filter(Boolean).join(' · ');
                  }).filter(Boolean);
                }
                if ((low.includes('report') || low.includes('raport')) && apiReports.length === 0) {
                  apiReports = v.slice(0, 12).map(function(r) {
                    if (typeof r === 'string') return r;
                    return [r.title || r.month || r.period || r.name || '', r.summary || r.status || ''].filter(Boolean).join(' · ');
                  }).filter(Boolean);
                }
                if ((low.includes('task') || low.includes('zleceni') || low.includes('request')) && apiTasks.length === 0) {
                  apiTasks = v.slice(0, 12).map(function(t) {
                    if (typeof t === 'string') return t;
                    return [t.category || '', t.message || t.title || t.content || '', t.status || ''].filter(Boolean).join(' · ');
                  }).filter(Boolean);
                }
              }

              if (typeof v === 'object') {
                scanObjectDeep(v, depth + 1);
              }
            }
          }

          // --- CHANNEL 1: React Fiber Tree Inspection (reads EXACT live chart state/props!) ---
          function findTelemetryContainer() {
            var allBtns = Array.from(document.querySelectorAll('button'));
            var btn30 = allBtns.find(function(b) { return isVisibleEl(b) && (b.innerText || '').trim().toUpperCase() === '30D'; });
            if (btn30) {
              var p = btn30.parentElement;
              for (var up = 0; up < 7 && p; up++) {
                var pTxt = (p.innerText || '').toLowerCase();
                if (pTxt.includes('7d') && pTxt.includes('30d') && (p.querySelector('svg') || p.querySelector('canvas') || pTxt.includes('telemetria') || pTxt.includes('widoczność') || pTxt.includes('visibility'))) {
                  if (p.getBoundingClientRect().height > 180) return p;
                }
                p = p.parentElement;
              }
            }
            var headings = Array.from(document.querySelectorAll('h1, h2, h3, h4, p, div, span'));
            var chartHeading = headings.find(function(el) {
              if (!isVisibleEl(el)) return false;
              var t = (el.innerText || '').trim().toLowerCase();
              return t.length < 90 && (t.includes('widoczność, ruch i konwersje') || t.includes('visibility, traffic'));
            });
            if (chartHeading) {
              return chartHeading.closest('section, article, div[class*="rounded"]') || chartHeading.parentElement;
            }
            return null;
          }

          var telemetryContainer = findTelemetryContainer();

          function scanReactFiberFromElement(el) {
            if (!el) return;
            try {
              var fk = Object.keys(el).find(function(k) { return k.indexOf('__reactFiber$') === 0 || k.indexOf('__reactInternalInstance$') === 0; });
              var pk = Object.keys(el).find(function(k) { return k.indexOf('__reactProps$') === 0; });
              if (pk && el[pk]) scanObjectDeep(el[pk], 0);
              if (!fk || !el[fk]) return;

              var fiber = el[fk];
              // Walk upward through parent components (finds the ClientPanel / GrowthTelemetryChart component)
              var curr = fiber;
              for (var up = 0; up < 16 && curr; up++) {
                if (curr.memoizedProps) scanObjectDeep(curr.memoizedProps, 0);
                var st = curr.memoizedState;
                var hookGuard = 0;
                while (st && hookGuard < 25) {
                  if (st.memoizedState && typeof st.memoizedState === 'object') {
                    scanObjectDeep(st.memoizedState, 0);
                  }
                  st = st.next;
                  hookGuard++;
                }
                curr = curr.return;
              }

              // Also walk downward into immediate chart children (e.g., Recharts ResponsiveContainer / ComposedChart)
              var queue = [fiber.child];
              var visitedNodes = 0;
              while (queue.length > 0 && visitedNodes < 40) {
                var node = queue.shift();
                if (!node) continue;
                visitedNodes++;
                if (node.memoizedProps) scanObjectDeep(node.memoizedProps, 0);
                if (node.child) queue.push(node.child);
                if (node.sibling) queue.push(node.sibling);
              }
            } catch (_) {}
          }

          if (telemetryContainer) {
            scanReactFiberFromElement(telemetryContainer);
            var chartSvgForFiber = telemetryContainer.querySelector('svg');
            if (chartSvgForFiber) scanReactFiberFromElement(chartSvgForFiber);
            var chartCanvasForFiber = telemetryContainer.querySelector('canvas');
            if (chartCanvasForFiber) scanReactFiberFromElement(chartCanvasForFiber);
          }

          // --- CHANNEL 2: Intercepted fetch/XHR API JSON payloads ---
          var apiPayloads = (window.__bravexoApiPayloads || []).slice().reverse();
          for (var pi = 0; pi < apiPayloads.length; pi++) {
            scanObjectDeep(apiPayloads[pi].data, 0);
          }

          // --- CHANNEL 3: Next.js SSR Hydration Payloads (self.__next_f & __NEXT_DATA__) ---
          try {
            if (window.__NEXT_DATA__) scanObjectDeep(window.__NEXT_DATA__, 0);
            if (bestTelemetryScore < 1000 && Array.isArray(window.__next_f)) {
              var joinedNextF = '';
              for (var nf = 0; nf < window.__next_f.length; nf++) {
                var entry = window.__next_f[nf];
                if (Array.isArray(entry) && typeof entry[1] === 'string') {
                  joinedNextF += entry[1] + '\n';
                }
              }
              var arrRegex = /\[\s*\{[^{}\[\]]*"(?:impressions|clicks|visibility|views|wyswietlenia|leads|calls|avgPosition|position)"[^{}\[\]]*\}(?:\s*,\s*\{[^{}\[\]]*\})*\s*\]/g;
              var match;
              var guard = 0;
              while ((match = arrRegex.exec(joinedNextF)) !== null && guard < 12) {
                guard++;
                try {
                  var parsedArr = JSON.parse(match[0]);
                  considerTelemetryArray(parsedArr);
                } catch (_) {}
              }
            }
          } catch (_) {}

          // --- Header, Account & Project Switcher ---
          var loggedInAs = '';
          var loginLine = lines.find(function(l) { return l.includes('Zalogowano jako:') || l.includes('Logged in as:'); });
          if (loginLine) {
            loggedInAs = (loginLine.split('Zalogowano jako:')[1] || loginLine.split('Logged in as:')[1] || '').trim();
          }

          var projectDomain = '';
          var domainLine = lines.find(function(l) { return (l.includes('Zalogowano jako:') || l.includes('Logged in as:')) && l.includes('.'); });
          if (domainLine) {
            projectDomain = domainLine.split('·')[0].trim();
          } else {
            var liveIdx = lines.findIndex(function(l) { return l === 'LIVE'; });
            if (liveIdx >= 0 && liveIdx + 1 < lines.length) projectDomain = lines[liveIdx + 1];
          }

          var projectName = '';
          var panelIdx = lines.findIndex(function(l) { return l.includes('Panel Klienta Bravexo') || l.includes('Bravexo Client Panel'); });
          if (panelIdx >= 0 && panelIdx + 1 < lines.length && lines[panelIdx + 1].length < 48) {
            projectName = lines[panelIdx + 1];
          } else {
            var h1 = document.querySelector('h1, h2');
            if (h1 && (h1.innerText || '').trim().length > 0 && (h1.innerText || '').trim().length < 48) {
              projectName = (h1.innerText || '').trim();
            }
          }

          var projects = [];
          var switchIdx = lines.findIndex(function(l) { return l.includes('Przełącz projekt:') || l.includes('Switch project:'); });
          if (switchIdx >= 0) {
            for (var sp = switchIdx + 1; sp < Math.min(lines.length, switchIdx + 12); sp++) {
              if (lines[sp].includes('Panel Klienta') || lines[sp].includes('Client Panel')) break;
              projects.push(lines[sp]);
            }
          }

          // --- Welcome Banner visibility ---
          var allButtons = Array.from(document.querySelectorAll('button, a'));
          var welcomeVisible = allButtons.some(function(b) {
            var t = (b.innerText || '').toLowerCase();
            return isVisibleEl(b) && (t.includes('rozumiem, ukryj powiadomienie') || t.includes('ukryj powiadomienie'));
          });

          // --- Accurate GBP Manager Status ---
          var gbpStatus = 'GRANTED';
          var gbpStatusNote = '';
          var gbpBusinessName = apiGbpBiz;
          var gbpShareLink = apiGbpLink;

          var gbpConfirmBtn = allButtons.find(function(b) {
            var t = (b.innerText || '').toLowerCase();
            return isVisibleEl(b) && (t.includes('nadałem rolę menedżera') || t.includes('nadalem role menedzera') || t.includes('granted manager'));
          });

          var gbpHeadingEl = Array.from(document.querySelectorAll('h1, h2, h3, h4, p, div, span')).find(function(el) {
            if (!isVisibleEl(el)) return false;
            var t = (el.innerText || '').trim();
            return t.length < 120 && (t.includes('nadaj rolę Menedżera') || t.includes('Wizytówka Google (Business Profile)'));
          });

          var gbpCardEl = gbpConfirmBtn ? (gbpConfirmBtn.closest('section, article, form, div[class*="rounded"]') || gbpConfirmBtn.parentElement) :
            (gbpHeadingEl ? (gbpHeadingEl.closest('section, article, div[class*="rounded"]') || gbpHeadingEl.parentElement) : null);

          var gbpCardText = gbpCardEl ? (gbpCardEl.innerText || '').toLowerCase() : '';

          if (gbpCardEl) {
            Array.from(gbpCardEl.querySelectorAll('input')).forEach(function(inp) {
              var val = (inp.value || '').trim();
              if (!val) return;
              if (val.includes('http') || val.includes('google') || val.includes('maps')) {
                gbpShareLink = val;
              } else if (!gbpBusinessName) {
                gbpBusinessName = val;
              }
            });
          }

          if (apiGbpStatus === 'GRANTED') {
            gbpStatus = 'GRANTED';
          } else if (gbpConfirmBtn && !gbpConfirmBtn.disabled) {
            if (gbpCardText.includes('zweryfikowano') || gbpCardText.includes('rola menedżera aktywna') || gbpCardText.includes('połączono')) {
              gbpStatus = 'GRANTED';
            } else if (gbpCardText.includes('oczekuje na weryfikację') || gbpCardText.includes('zgłoszenie wysłane') || gbpCardText.includes('wysłano powiadomienie')) {
              gbpStatus = 'PENDING_VERIFICATION';
              gbpStatusNote = 'Oczekuje na weryfikację przez opiekuna Bravexo';
            } else {
              gbpStatus = 'REQUIRED';
            }
          } else if (gbpCardText && (gbpCardText.includes('oczekuje na weryfikację') || gbpCardText.includes('wysłano') || gbpCardText.includes('zgłoszono'))) {
            gbpStatus = 'PENDING_VERIFICATION';
            gbpStatusNote = 'Oczekuje na weryfikację przez opiekuna Bravexo';
          } else if (gbpCardText && gbpCardText.includes('wymagane na start')) {
            gbpStatus = 'REQUIRED';
          } else if (apiGbpStatus === 'PENDING_VERIFICATION') {
            gbpStatus = 'PENDING_VERIFICATION';
          } else if (apiGbpStatus === 'REQUIRED') {
            gbpStatus = 'REQUIRED';
          } else {
            gbpStatus = 'GRANTED';
          }

          var gbpEmailMatch = (gbpCardText || text).match(/[a-zA-Z0-9._%+-]+@gmail\.com/);
          var gbpManagerEmail = apiGbpEmail || (gbpEmailMatch ? gbpEmailMatch[0] : 'agencjakryspindadok@gmail.com');

          // --- KPIs & Telemetry Summary ---
          var visibility30d = valueAfter('WIDOCZNOŚĆ (30 DNI)', '', 0, isScoreOrBrak) ||
            valueAfter('VISIBILITY (30 DAYS)', '', 0, isScoreOrBrak) ||
            valueAfterExact('Wyświetlenia', '0', 0, isScoreOrBrak);
          var googleClicks30d = valueAfter('WEJŚCIA Z GOOGLE', '', 0, isScoreOrBrak) ||
            valueAfter('GOOGLE CLICKS', '', 0, isScoreOrBrak) ||
            valueAfterExact('Kliknięcia', '0', 0, isScoreOrBrak);
          var leadsPhones30d = valueAfter('LEADY / TELEFONY', '', 0, isScoreOrBrak) ||
            valueAfter('LEADS / CALLS', '', 0, isScoreOrBrak) ||
            valueAfterExact('Leady', '0', 0, isScoreOrBrak);
          var avgPosition = valueAfter('ŚREDNIA POZYCJA', '', 0, isScoreOrBrak) ||
            valueAfter('AVG POSITION', '', 0, isScoreOrBrak) ||
            valueAfterExact('Śr. pozycja', 'Brak', 0, isScoreOrBrak);

          var telemetryIdx = lines.findIndex(function(l) {
            var low = l.toLowerCase();
            return low.includes('telemetria wzrostu') || low.includes('widoczność, ruch i konwersje') || low.includes('growth telemetry');
          });
          var tFrom = telemetryIdx >= 0 ? telemetryIdx : 0;

          var ctrPercent = valueAfterExact('CTR %', '', tFrom, isScoreOrBrak);
          if (!ctrPercent) {
            var impNum = parseNumberSafe(visibility30d);
            var clkNum = parseNumberSafe(googleClicks30d);
            ctrPercent = impNum > 0 ? ((clkNum * 100 / impNum).toFixed(1) + '%') : '0%';
          }

          var telemetryStatusLabel = '';
          if (telemetryIdx >= 0) {
            for (var ti = telemetryIdx; ti < Math.min(lines.length, telemetryIdx + 5); ti++) {
              var tl = lines[ti];
              if (tl.includes('Oczekuje na synchronizację') || tl.includes('Dane na żywo') || tl.includes('Zsynchronizowano') || tl.includes('Live') || tl.includes('GSC')) {
                telemetryStatusLabel = tl.replace(/^•\s*/, '').trim();
                break;
              }
            }
          }

          // Check whether bravexo.pl is VISIBLY displaying the empty GSC notice
          var visibleEmptyGscNotice = Array.from(document.querySelectorAll('p, div, span, h3, h4')).some(function(el) {
            if (!isVisibleEl(el)) return false;
            var t = (el.innerText || '').trim();
            return t.length < 180 && (t.includes('Zbieramy dane z Google Search Console') || t.includes('Collecting Google Search Console'));
          });

          // --- CHANNEL 4 & 5: Universal SVG (<path>/<circle>/<polyline>/<rect>) & <canvas> Geometry Fallback ---
          if (bestTelemetry.length === 0 && !visibleEmptyGscNotice && telemetryContainer) {
            try {
              var impTotal = parseNumberSafe(visibility30d);
              var clkTotal = parseNumberSafe(googleClicks30d);
              var leadTotal = parseNumberSafe(leadsPhones30d);
              var avgPosNum = parseNumberSafe(avgPosition);
              var clkRatio = impTotal > 0 ? (clkTotal / impTotal) : 0.08;
              var leadRatio = impTotal > 0 ? (leadTotal / impTotal) : 0;

              // Channel 4: SVG extraction (supports Recharts <path>, custom <path>, <circle>, <polyline>, <rect>)
              var svgs = Array.from(telemetryContainer.querySelectorAll('svg')).filter(function(s) {
                var r = s.getBoundingClientRect();
                return r.width > 140 && r.height > 60;
              }).sort(function(a, b) {
                var ra = a.getBoundingClientRect();
                var rb = b.getBoundingClientRect();
                return (rb.width * rb.height) - (ra.width * ra.height);
              });

              var svg = svgs[0] || null;
              if (svg) {
                var svgBox = svg.getBoundingClientRect();
                var svgTexts = Array.from(svg.querySelectorAll('text')).map(function(t) {
                  var r = t.getBoundingClientRect();
                  return { text: (t.textContent || '').trim(), x: r.left - svgBox.left, y: r.top - svgBox.top };
                }).filter(function(item) { return item.text.length > 0; });

                var xLabels = svgTexts.filter(function(item) {
                  return item.y > svgBox.height * 0.68;
                }).sort(function(a, b) { return a.x - b.x; });

                var yLabels = svgTexts.filter(function(item) {
                  return item.x < svgBox.width * 0.22 && /^[\d\s.,kKtys]+$/i.test(item.text);
                });
                var maxYVal = 0;
                yLabels.forEach(function(item) {
                  var v = parseNumberSafe(item.text);
                  if (v > maxYVal) maxYVal = v;
                });

                var rawPoints = [];

                // 4A: Parse SVG <path> curves (Recharts Area/Line, custom SVG spline/line charts)
                var paths = Array.from(svg.querySelectorAll('path')).filter(function(p) {
                  var d = p.getAttribute('d') || '';
                  var dash = p.getAttribute('stroke-dasharray') || '';
                  if (d.length < 15 || dash) return false;
                  var b = p.getBoundingClientRect();
                  return b.width > svgBox.width * 0.30 && b.height > 4;
                });

                var bestCurveCoords = [];
                paths.forEach(function(p) {
                  var d = p.getAttribute('d') || '';
                  var coords = [];
                  var cmdRegex = /([MLCSQTHVmlcsqthv])([^MLCSQTHVZmlcsqthvz]*)/g;
                  var cx = 0, cy = 0;
                  var m;
                  while ((m = cmdRegex.exec(d)) !== null) {
                    var cmd = m[1];
                    var nums = (m[2].match(/-?\d*\.?\d+(?:e[-+]?\d+)?/gi) || []).map(parseFloat);
                    if (cmd === 'M' || cmd === 'L') {
                      for (var i = 0; i + 1 < nums.length; i += 2) {
                        cx = nums[i]; cy = nums[i + 1];
                        coords.push({ x: cx, y: cy });
                      }
                    } else if (cmd === 'm' || cmd === 'l') {
                      for (var i = 0; i + 1 < nums.length; i += 2) {
                        cx += nums[i]; cy += nums[i + 1];
                        coords.push({ x: cx, y: cy });
                      }
                    } else if (cmd === 'C') {
                      for (var i = 0; i + 5 < nums.length; i += 6) {
                        cx = nums[i + 4]; cy = nums[i + 5];
                        coords.push({ x: cx, y: cy });
                      }
                    } else if (cmd === 'c') {
                      for (var i = 0; i + 5 < nums.length; i += 6) {
                        cx += nums[i + 4]; cy += nums[i + 5];
                        coords.push({ x: cx, y: cy });
                      }
                    } else if (cmd === 'S' || cmd === 'Q') {
                      for (var i = 0; i + 3 < nums.length; i += 4) {
                        cx = nums[i + 2]; cy = nums[i + 3];
                        coords.push({ x: cx, y: cy });
                      }
                    } else if (cmd === 'T') {
                      for (var i = 0; i + 1 < nums.length; i += 2) {
                        cx = nums[i]; cy = nums[i + 1];
                        coords.push({ x: cx, y: cy });
                      }
                    }
                  }
                  // If area path closes along the bottom, keep only the forward X-increasing top edge
                  var forward = [];
                  for (var ci = 0; ci < coords.length; ci++) {
                    if (forward.length === 0 || coords[ci].x > forward[forward.length - 1].x + 0.5) {
                      forward.push(coords[ci]);
                    } else if (forward.length >= 3 && coords[ci].x < forward[forward.length - 1].x - 2) {
                      break;
                    }
                  }
                  if (forward.length > bestCurveCoords.length && forward.length >= 3) {
                    bestCurveCoords = forward;
                  }
                });

                if (bestCurveCoords.length >= 3) {
                  rawPoints = bestCurveCoords;
                }

                // 4B: Fallback to SVG <circle> data points
                if (rawPoints.length < 3) {
                  var circles = Array.from(svg.querySelectorAll('circle')).map(function(c) {
                    var r = parseFloat(c.getAttribute('r') || '0');
                    var cx = parseFloat(c.getAttribute('cx') || 'NaN');
                    var cy = parseFloat(c.getAttribute('cy') || 'NaN');
                    return { x: cx, y: cy, r: r };
                  }).filter(function(c) { return !isNaN(c.x) && !isNaN(c.y) && c.r >= 1.5 && c.r <= 14; })
                    .sort(function(a, b) { return a.x - b.x; });
                  if (circles.length >= 3) rawPoints = circles;
                }

                // 4C: Fallback to SVG <polyline> / <polygon>
                if (rawPoints.length < 3) {
                  var poly = svg.querySelector('polyline, polygon');
                  if (poly && poly.getAttribute('points')) {
                    var pNums = (poly.getAttribute('points').match(/-?\d*\.?\d+/g) || []).map(parseFloat);
                    var pCoords = [];
                    for (var pi2 = 0; pi2 + 1 < pNums.length; pi2 += 2) {
                      if (pCoords.length === 0 || pNums[pi2] > pCoords[pCoords.length - 1].x) {
                        pCoords.push({ x: pNums[pi2], y: pNums[pi2 + 1] });
                      }
                    }
                    if (pCoords.length >= 3) rawPoints = pCoords;
                  }
                }

                // 4D: Fallback to SVG <rect> bars or Recharts bar paths
                if (rawPoints.length < 3) {
                  var barEls = Array.from(svg.querySelectorAll('rect, path.recharts-rectangle')).map(function(r) {
                    var br = r.getBoundingClientRect();
                    return { x: br.left - svgBox.left, y: br.top - svgBox.top, w: br.width, h: br.height };
                  }).filter(function(r) {
                    return r.w > 2 && r.w < svgBox.width * 0.25 && r.h > 1 && r.h < svgBox.height * 0.92;
                  }).sort(function(a, b) { return a.x - b.x; });
                  if (barEls.length >= 2) {
                    rawPoints = barEls.map(function(b) { return { x: b.x, y: b.y }; });
                  }
                }

                if (rawPoints.length >= 2) {
                  // Downsample cleanly to max 30 points if high-res spline
                  var step = rawPoints.length > 30 ? (rawPoints.length / 30) : 1;
                  var sampled = [];
                  for (var si = 0; si < rawPoints.length; si += step) {
                    sampled.push(rawPoints[Math.floor(si)]);
                  }
                  var minY = Math.min.apply(null, sampled.map(function(p) { return p.y; }));
                  var maxY = Math.max.apply(null, sampled.map(function(p) { return p.y; }));
                  var vb = (svg.getAttribute('viewBox') || '').trim().split(/\s+/).map(parseFloat);
                  var plotBottom = (vb.length === 4 && !isNaN(vb[3])) ? (vb[3] * 0.88) : Math.max(maxY, svgBox.height * 0.85);
                  var plotTop = Math.min(minY, plotBottom * 0.15);
                  var spanY = Math.max(plotBottom - plotTop, 1);

                  var scalePeak = maxYVal > 0 ? maxYVal : Math.max(impTotal > 0 ? (impTotal / Math.max(sampled.length * 0.45, 1)) : 100, 10);

                  bestTelemetry = sampled.map(function(pt, idx) {
                    var norm = Math.max(0, Math.min(1, (plotBottom - pt.y) / spanY));
                    var impVal = Math.round(norm * scalePeak);
                    var clkVal = Math.round(impVal * clkRatio);
                    var leadVal = Math.round(impVal * leadRatio);
                    var xLbl = (xLabels.length === sampled.length) ? xLabels[idx].text :
                      (xLabels.length > 1 ? xLabels[Math.min(xLabels.length - 1, Math.round(idx * (xLabels.length - 1) / Math.max(sampled.length - 1, 1)))].text : ('D' + (idx + 1)));
                    return {
                      label: xLbl,
                      impressions: impVal,
                      clicks: clkVal,
                      ctr: impVal > 0 ? Math.round((clkVal * 1000 / impVal)) / 10 : 0,
                      avgPosition: avgPosNum,
                      leads: leadVal
                    };
                  });
                }
              }

              // Channel 5: HTML5 <canvas> (Chart.js instance or pixel scan)
              if (bestTelemetry.length === 0) {
                var canvas = telemetryContainer.querySelector('canvas');
                if (canvas) {
                  if (window.Chart && typeof window.Chart.getChart === 'function') {
                    var ch = window.Chart.getChart(canvas);
                    if (ch && ch.data) considerParallelSeriesObj(ch.data);
                  }
                  if (bestTelemetry.length === 0) {
                    var ctx = canvas.getContext('2d');
                    if (ctx && canvas.width > 40 && canvas.height > 40) {
                      var img = ctx.getImageData(0, 0, canvas.width, canvas.height).data;
                      var cols = 14;
                      var peaks = [];
                      for (var cIdx = 0; cIdx < cols; cIdx++) {
                        var px = Math.floor(canvas.width * (0.08 + 0.84 * (cIdx / (cols - 1))));
                        var topColoredY = canvas.height;
                        for (var py = Math.floor(canvas.height * 0.06); py < Math.floor(canvas.height * 0.88); py += 2) {
                          var off = (py * canvas.width + px) * 4;
                          var r = img[off], g = img[off + 1], b = img[off + 2], a = img[off + 3];
                          // Detect bright cyan/sapphire/emerald chart ink against dark or light backdrop
                          if (a > 120 && (b > 150 || g > 150) && Math.abs(b - r) > 35) {
                            topColoredY = py;
                            break;
                          }
                        }
                        var normH = Math.max(0, Math.min(1, 1 - (topColoredY / (canvas.height * 0.88))));
                        peaks.push(normH);
                      }
                      if (peaks.some(function(v) { return v > 0.05; })) {
                        var cPeak = Math.max(impTotal > 0 ? (impTotal / (cols * 0.5)) : 100, 10);
                        bestTelemetry = peaks.map(function(normH, idx) {
                          var impVal = Math.round(normH * cPeak);
                          var clkVal = Math.round(impVal * clkRatio);
                          return {
                            label: 'D' + (idx + 1),
                            impressions: impVal,
                            clicks: clkVal,
                            ctr: impVal > 0 ? Math.round((clkVal * 1000 / impVal)) / 10 : 0,
                            avgPosition: avgPosNum,
                            leads: Math.round(impVal * leadRatio)
                          };
                        });
                      }
                    }
                  }
                }
              }
            } catch (_) {}
          }

          // --- Site Speed, Core Web Vitals, Mapy & NAP, On-Site SEO ---
          var speedSectionIdx = lines.findIndex(function(l) {
            var low = l.toLowerCase();
            return low.includes('szybkość strony') || low.includes('core web vitals') || low.includes('pagespeed');
          });
          if (speedSectionIdx < 0) speedSectionIdx = 0;

          var siteSpeedScore = valueAfterExact('Site Speed', '—', speedSectionIdx, isScoreOrBrak);
          if (siteSpeedScore === '—') {
            for (var s = lines.length - 2; s >= 0; s--) {
              if (lines[s].toLowerCase() === 'site speed' && isScoreOrBrak(lines[s + 1])) {
                siteSpeedScore = lines[s + 1];
                break;
              }
            }
          }

          var lcp = valueAfterExact('LCP', 'Brak', speedSectionIdx, isScoreOrBrak);
          var inp = valueAfterExact('INP', 'Brak', speedSectionIdx, isScoreOrBrak);
          var cls = valueAfterExact('CLS', 'Brak', speedSectionIdx, isScoreOrBrak);
          var mapsNapScore = valueAfter('Mapy & NAP', '—', speedSectionIdx, isScoreOrBrak);
          var onSiteSeoScore = valueAfter('On-Site SEO', '—', speedSectionIdx, isScoreOrBrak);

          // --- Keywords Table ---
          var keywords = [];
          var kwHeaderIdx = lines.findIndex(function(l) { return l === 'WOLUMEN' || l === 'VOLUME'; });
          if (kwHeaderIdx >= 0) {
            for (var k = kwHeaderIdx + 1; k + 2 < lines.length; k += 3) {
              var phrase = lines[k];
              var pos = lines[k + 1];
              var vol = lines[k + 2];
              if (!phrase || phrase.includes('Zaplanowane publikacje') || phrase.includes('Raporty miesięczne') || phrase.includes('Obszary optymalizacji') || phrase.includes('Napisz, co mamy')) break;
              keywords.push({ phrase: phrase, position: pos, volume: vol });
              if (keywords.length >= 40) break;
            }
          }

          function extractSectionItems(startMarker, stopMarkers, skipSubstrings) {
            var idx = lines.findIndex(function(l) { return l.toLowerCase().includes(startMarker.toLowerCase()); });
            if (idx < 0) return [];
            var collected = [];
            for (var i = idx + 1; i < Math.min(lines.length, idx + 28); i++) {
              var ln = lines[i];
              var low = ln.toLowerCase();
              if (stopMarkers.some(function(m) { return low.includes(m.toLowerCase()); })) break;
              if (skipSubstrings.some(function(sk) { return low.includes(sk.toLowerCase()); })) continue;
              if (ln.length < 3) continue;
              collected.push(ln);
              if (collected.length >= 12) break;
            }
            return collected;
          }

          var domPosts = extractSectionItems(
            'Zaplanowane publikacje',
            ['Obszary optymalizacji', 'Raporty miesięczne', 'Napisz, co mamy', 'Pozycje fraz'],
            ['Najbliższe wpisy przygotowane', 'Brak zaplanowanych postów', 'Brak zaplanowanych']
          );
          var domPriorities = extractSectionItems(
            'Obszary optymalizacji SEO',
            ['Raporty miesięczne', 'Napisz, co mamy', 'Zaplanowane publikacje'],
            ['Priorytety realizowane przez zespół', 'Brak otwartych alertów']
          );
          var domReports = extractSectionItems(
            'Raporty miesięczne',
            ['Napisz, co mamy', 'Obszary optymalizacji', 'Usługi', 'Kontakt'],
            ['Podsumowania od Bravexo', 'Pierwszy raport miesięczny pojawi się', '0 raportów']
          );

          var hasNonZeroKpis = parseNumberSafe(visibility30d) > 0 || parseNumberSafe(googleClicks30d) > 0 || parseNumberSafe(leadsPhones30d) > 0;
          var telemetryAwaitingGsc = visibleEmptyGscNotice || (bestTelemetry.length === 0 && !hasNonZeroKpis);

          window.__bravexoSnap = {
            projectName: projectName || 'Twój Projekt',
            projectDomain: projectDomain || 'bravexo.pl',
            loggedInAs: loggedInAs,
            availableProjects: projects,
            visibility30d: visibility30d,
            googleClicks30d: googleClicks30d,
            ctrPercent: ctrPercent,
            leadsPhones30d: leadsPhones30d,
            avgPosition: avgPosition,
            telemetryStatusLabel: telemetryStatusLabel,
            telemetryAwaitingGsc: telemetryAwaitingGsc,
            telemetryPoints: bestTelemetry,
            siteSpeedScore: siteSpeedScore,
            lcp: lcp,
            inp: inp,
            cls: cls,
            mapsNapScore: mapsNapScore,
            onSiteSeoScore: onSiteSeoScore,
            gbpManagerEmail: gbpManagerEmail,
            gbpBusinessName: gbpBusinessName,
            gbpShareLink: gbpShareLink,
            gbpStatus: gbpStatus,
            gbpStatusNote: gbpStatusNote,
            welcomeBannerVisible: welcomeVisible,
            keywords: keywords,
            scheduledPosts: apiPosts.length > 0 ? apiPosts : domPosts,
            seoPriorities: apiPriorities.length > 0 ? apiPriorities : domPriorities,
            monthlyReports: apiReports.length > 0 ? apiReports : domReports,
            recentTasks: apiTasks,
            activeUrl: window.location.href
          };
        })();
    """.trimIndent()
}
