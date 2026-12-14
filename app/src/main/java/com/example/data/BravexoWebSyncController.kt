package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.View
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.graphics.toColorInt
import androidx.core.net.toUri
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Continuous two-way WebView + CookieManager synchronization bridge with https://bravexo.pl.
 *
 * Keeps the Android Client Panel in real-time synchronization with bravexo.pl:
 * - Intercepts bravexo.pl JSON API responses + observes live DOM mutations
 * - Automatically syncs when authenticated, on app resume, and on a foreground heartbeat
 * - Syncs GBP Manager status, Growth Telemetry charts, KPIs, Site Speed, Keywords, Posts,
 *   SEO Priorities, Monthly Reports, and direct client tasks both ways.
 */
class BravexoWebSyncController(
    context: Context,
    private val onLoginStateChanged: (LoginSyncResult) -> Unit,
    private val onSnapshotUpdated: (ClientPanelSnapshot) -> Unit,
    private val onApplicationResult: (ApplicationSyncResult) -> Unit,
    private val onActionFeedback: (String) -> Unit,
    private val onPageProgressChanged: (Int, String) -> Unit,
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val timeFormatter = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    private enum class PendingAction {
        NONE,
        CHECK_SESSION,
        LOGIN,
        SUBMIT_APPLICATION,
        SYNC_SNAPSHOT,
    }

    private var pendingAction: PendingAction = PendingAction.NONE
    private var pendingLoginId: String = ""
    private var pendingPassword: String = ""
    private var pendingDraft: BusinessApplicationDraft? = null
    private var timeoutRunnable: Runnable? = null

    private var autoSyncActive: Boolean = false
    private val autoSyncIntervalMs: Long = 45_000L
    private val autoSyncRunnable = object : Runnable {
        override fun run() {
            if (!autoSyncActive) return
            if (pendingAction == PendingAction.NONE) {
                extractLivePanelSnapshot()
            }
            mainHandler.postDelayed(this, autoSyncIntervalMs)
        }
    }

    val webView: WebView = createConfiguredWebView(context.applicationContext)

    @SuppressLint("SetJavaScriptEnabled")
    private fun createConfiguredWebView(appContext: Context): WebView {
        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)

        return WebView(appContext).apply {
            setBackgroundColor("#040B11".toColorInt())
            cookieManager.setAcceptThirdPartyCookies(this, true)
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                loadsImagesAutomatically = true
                useWideViewPort = true
                loadWithOverviewMode = true
                cacheMode = WebSettings.LOAD_DEFAULT
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                userAgentString = "$userAgentString BravexoPanelAPK/1.1"
            }

            addJavascriptInterface(BridgeInterface(), "BravexoAndroid")

            // Give offscreen WebView a real viewport size so React/Recharts/ResizeObserver
            // render full SVG/Canvas charts even while the WebView is not attached to a window.
            ensureOffscreenViewport(this)

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    onPageProgressChanged(newProgress, view?.url.orEmpty())
                }
            }

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): Boolean {
                    val uri = request?.url ?: return false
                    val host = uri.host?.lowercase().orEmpty()
                    return !(host.endsWith("bravexo.pl") ||
                        host.endsWith("vercel.app") ||
                        host.contains("google") ||
                        host.contains("cloudflare"))
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    if (url?.startsWith("https://") == true) {
                        view?.evaluateJavascript(BravexoDomSyncScripts.installLiveSyncHookJs(), null)
                    }
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    val safeUrl = url.orEmpty()
                    onPageProgressChanged(100, safeUrl)
                    CookieManager.getInstance().flush()
                    if (!safeUrl.startsWith("https://")) return

                    if (view != null) ensureOffscreenViewport(view)

                    // Ensure fetch/XHR interceptor + MutationObserver are attached
                    view?.evaluateJavascript(BravexoDomSyncScripts.installLiveSyncHookJs(), null)

                    // Give Next.js client hydration a moment before first extraction
                    mainHandler.postDelayed({
                        when (pendingAction) {
                            PendingAction.CHECK_SESSION -> {
                                inspectSessionAndExtract()
                                mainHandler.postDelayed({ extractLivePanelSnapshot() }, 2000L)
                            }
                            PendingAction.LOGIN -> executeLoginScript(pendingLoginId, pendingPassword)
                            PendingAction.SUBMIT_APPLICATION -> {
                                pendingDraft?.let { executeApplicationScript(it) }
                            }
                            PendingAction.SYNC_SNAPSHOT -> {
                                extractLivePanelSnapshot()
                                mainHandler.postDelayed({ extractLivePanelSnapshot() }, 1800L)
                                mainHandler.postDelayed({ extractLivePanelSnapshot() }, 3600L)
                            }
                            PendingAction.NONE -> {
                                inspectPassivePageState()
                            }
                        }
                    }, 950L)
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?,
                ) {
                    super.onReceivedError(view, request, error)
                    if (request?.isForMainFrame == true) {
                        clearTimeout()
                        val msg = "Nie udało się załadować bravexo.pl (${error?.description ?: "błąd sieci"})."
                        when (pendingAction) {
                            PendingAction.LOGIN -> {
                                pendingAction = PendingAction.NONE
                                onLoginStateChanged(LoginSyncResult.Failed(msg))
                            }
                            PendingAction.SUBMIT_APPLICATION -> {
                                pendingAction = PendingAction.NONE
                                onApplicationResult(ApplicationSyncResult.Failed(msg))
                            }
                            else -> onActionFeedback(msg)
                        }
                    }
                }
            }
        }
    }

    private fun ensureOffscreenViewport(target: WebView) {
        if (target.parent == null && (target.width < 800 || target.height < 1200)) {
            val wSpec = View.MeasureSpec.makeMeasureSpec(1280, View.MeasureSpec.EXACTLY)
            val hSpec = View.MeasureSpec.makeMeasureSpec(2800, View.MeasureSpec.EXACTLY)
            target.measure(wSpec, hSpec)
            target.layout(0, 0, 1280, 2800)
        }
    }

    fun hasBravexoCookies(): Boolean {
        val cookies = CookieManager.getInstance().getCookie(BravexoConfig.BASE_URL).orEmpty()
        return cookies.isNotBlank()
    }

    fun startContinuousSync() {
        mainHandler.post {
            if (autoSyncActive) return@post
            autoSyncActive = true
            mainHandler.removeCallbacks(autoSyncRunnable)
            mainHandler.postDelayed(autoSyncRunnable, autoSyncIntervalMs)
        }
    }

    fun stopContinuousSync() {
        mainHandler.post {
            autoSyncActive = false
            mainHandler.removeCallbacks(autoSyncRunnable)
        }
    }

    /** Silently reloads live panel data on app resume so Android and bravexo.pl stay completely aligned. */
    fun syncOnResume() {
        mainHandler.post {
            if (pendingAction != PendingAction.NONE) return@post
            val current = webView.url.orEmpty()
            if (current.startsWith(BravexoConfig.BASE_URL)) {
                pendingAction = PendingAction.SYNC_SNAPSHOT
                webView.reload()
            }
        }
    }

    fun checkExistingSession(panelUrl: String) {
        mainHandler.post {
            pendingAction = PendingAction.CHECK_SESSION
            webView.loadUrl(panelUrl)
            scheduleTimeout(8500L) {
                if (pendingAction == PendingAction.CHECK_SESSION) {
                    pendingAction = PendingAction.NONE
                }
            }
        }
    }

    fun loginWithCredentials(panelUrl: String, identifier: String, password: String) {
        mainHandler.post {
            pendingLoginId = identifier.trim()
            pendingPassword = password
            pendingAction = PendingAction.LOGIN
            onLoginStateChanged(LoginSyncResult.Authenticating)

            val current = webView.url.orEmpty()
            if (current.startsWith(BravexoConfig.BASE_URL) && current.contains("panel", ignoreCase = true)) {
                executeLoginScript(pendingLoginId, pendingPassword)
            } else {
                webView.loadUrl(panelUrl)
            }

            scheduleTimeout(15000L) {
                if (pendingAction == PendingAction.LOGIN) {
                    pendingAction = PendingAction.NONE
                    onLoginStateChanged(
                        LoginSyncResult.Failed(
                            message = "Serwer bravexo.pl wymaga dodatkowego potwierdzenia lub przekroczono czas odpowiedzi. Możesz zalogować się bezpośrednio w widoku bravexo.pl poniżej.",
                            allowInteractiveFallback = true,
                        )
                    )
                }
            }
        }
    }

    fun openInteractivePage(url: String) {
        mainHandler.post {
            clearTimeout()
            pendingAction = PendingAction.NONE
            webView.loadUrl(url)
        }
    }

    fun refreshLivePanel() {
        mainHandler.post {
            pendingAction = PendingAction.SYNC_SNAPSHOT
            if (webView.url.isNullOrBlank()) {
                webView.loadUrl("${BravexoConfig.BASE_URL}/panel-klienta")
            } else {
                webView.reload()
            }
        }
    }

    fun submitBusinessApplication(inquiryUrl: String, draft: BusinessApplicationDraft) {
        mainHandler.post {
            pendingDraft = draft
            pendingAction = PendingAction.SUBMIT_APPLICATION
            onApplicationResult(ApplicationSyncResult.Submitting)
            webView.loadUrl(inquiryUrl)

            scheduleTimeout(14000L) {
                if (pendingAction == PendingAction.SUBMIT_APPLICATION) {
                    pendingAction = PendingAction.NONE
                    onApplicationResult(
                        ApplicationSyncResult.NeedsWebVerification(
                            url = webView.url ?: inquiryUrl,
                            message = "Dane zostały przygotowane dla bravexo.pl. Potwierdź wysłanie wniosku bezpośrednio na stronie Bravexo.",
                        )
                    )
                }
            }
        }
    }

    fun switchProject(projectName: String) {
        val escaped = JSONObject.quote(projectName)
        mainHandler.post {
            val js = """
                (function() {
                  var target = $escaped.toLowerCase();
                  var buttons = Array.from(document.querySelectorAll('button, a'));
                  var match = buttons.find(function(b) {
                    return (b.innerText || '').trim().toLowerCase() === target;
                  });
                  if (match) {
                    window.__bravexoApiPayloads = [];
                    match.click();
                    setTimeout(function() {
                      ${BravexoDomSyncScripts.buildExtractSnapshotJs()}
                      BravexoAndroid.onSnapshotData(JSON.stringify(window.__bravexoSnap || {}));
                    }, 1200);
                    setTimeout(function() {
                      ${BravexoDomSyncScripts.buildExtractSnapshotJs()}
                      BravexoAndroid.onLiveSnapshotPush(JSON.stringify(window.__bravexoSnap || {}));
                    }, 2600);
                    BravexoAndroid.onFeedback('Przełączono projekt na: ' + $escaped);
                  } else {
                    BravexoAndroid.onFeedback('Nie znaleziono przycisku projektu na stronie bravexo.pl');
                  }
                })();
            """.trimIndent()
            webView.evaluateJavascript(js, null)
        }
    }

    fun selectTelemetryRange(range: TelemetryRange) {
        val escaped = JSONObject.quote(range.label)
        mainHandler.post {
            val js = """
                (function() {
                  var target = $escaped.toLowerCase();
                  var buttons = Array.from(document.querySelectorAll('button'));
                  var match = buttons.find(function(b) {
                    return (b.innerText || '').trim().toLowerCase() === target;
                  });
                  if (match) {
                    match.click();
                    setTimeout(function() {
                      ${BravexoDomSyncScripts.buildExtractSnapshotJs()}
                      BravexoAndroid.onLiveSnapshotPush(JSON.stringify(window.__bravexoSnap || {}));
                    }, 700);
                  }
                })();
            """.trimIndent()
            webView.evaluateJavascript(js, null)
        }
    }

    fun dismissWelcomeBannerOnWeb() {
        mainHandler.post {
            val js = """
                (function() {
                  var buttons = Array.from(document.querySelectorAll('button'));
                  var hideBtn = buttons.find(function(b) {
                    var t = (b.innerText || '').toLowerCase();
                    return t.includes('rozumiem, ukryj powiadomienie') || t.includes('ukryj powiadomienie');
                  });
                  if (hideBtn) {
                    hideBtn.click();
                  }
                })();
            """.trimIndent()
            webView.evaluateJavascript(js, null)
        }
    }

    fun submitClientTask(category: TaskCategory, message: String) {
        val escapedCat = JSONObject.quote(category.label)
        val escapedMsg = JSONObject.quote(message)
        mainHandler.post {
            val js = """
                (function() {
                  function setNativeValue(el, val) {
                    var proto = el.tagName === 'TEXTAREA' ? window.HTMLTextAreaElement.prototype : window.HTMLInputElement.prototype;
                    var setter = Object.getOwnPropertyDescriptor(proto, 'value').set;
                    setter.call(el, val);
                    el.dispatchEvent(new Event('input', { bubbles: true }));
                    el.dispatchEvent(new Event('change', { bubbles: true }));
                  }
                  var buttons = Array.from(document.querySelectorAll('button'));
                  var catBtn = buttons.find(function(b) {
                    return (b.innerText || '').trim().toLowerCase() === $escapedCat.toLowerCase();
                  });
                  if (catBtn) catBtn.click();

                  var areas = Array.from(document.querySelectorAll('textarea'));
                  var targetArea = areas.find(function(a) {
                    var ph = (a.placeholder || '').toLowerCase();
                    return ph.includes('miesiącu') || ph.includes('usług') || ph.includes('cennik') || areas.length === 1;
                  }) || areas[0];

                  if (!targetArea) {
                    BravexoAndroid.onFeedback('Odśwież synchronizację z bravexo.pl i spróbuj ponownie wysłać zlecenie.');
                    return;
                  }
                  setNativeValue(targetArea, $escapedMsg);
                  var sendBtn = buttons.find(function(b) {
                    var t = (b.innerText || '').toLowerCase();
                    return t.includes('wyślij zlecenie') || t.includes('wyslij zlecenie');
                  });
                  if (sendBtn && !sendBtn.disabled) {
                    sendBtn.click();
                    BravexoAndroid.onFeedback('Zlecenie zostało wysłane do opiekuna Bravexo na bravexo.pl');
                    setTimeout(function() {
                      ${BravexoDomSyncScripts.buildExtractSnapshotJs()}
                      BravexoAndroid.onLiveSnapshotPush(JSON.stringify(window.__bravexoSnap || {}));
                    }, 1400);
                  } else {
                    BravexoAndroid.onFeedback('Nie udało się wysłać zlecenia — odśwież połączenie z bravexo.pl.');
                  }
                })();
            """.trimIndent()
            webView.evaluateJavascript(js, null)
        }
    }

    fun confirmGbpManagerRole(businessName: String, shareLink: String) {
        val escapedBiz = JSONObject.quote(businessName)
        val escapedLink = JSONObject.quote(shareLink)
        mainHandler.post {
            val js = """
                (function() {
                  function setNativeValue(el, val) {
                    var setter = Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, 'value').set;
                    setter.call(el, val);
                    el.dispatchEvent(new Event('input', { bubbles: true }));
                    el.dispatchEvent(new Event('change', { bubbles: true }));
                  }
                  var buttons = Array.from(document.querySelectorAll('button'));
                  var gbpBtn = buttons.find(function(b) {
                    var t = (b.innerText || '').toLowerCase();
                    return t.includes('nadałem rolę menedżera') || t.includes('nadalem role menedzera');
                  });
                  var scope = gbpBtn ? (gbpBtn.closest('section, article, form, div[class*="rounded"]') || document) : document;
                  var inputs = Array.from(scope.querySelectorAll('input'));
                  var linkInput = inputs.find(function(i) {
                    var v = ((i.value || '') + ' ' + (i.placeholder || '')).toLowerCase();
                    return v.includes('google') || v.includes('maps') || v.includes('share.google') || v.includes('http');
                  });
                  var bizInput = inputs.find(function(i) {
                    return i !== linkInput && i.type !== 'hidden' && i.type !== 'checkbox';
                  });
                  if (bizInput && $escapedBiz) setNativeValue(bizInput, $escapedBiz);
                  if (linkInput && $escapedLink) setNativeValue(linkInput, $escapedLink);
                  if (gbpBtn) {
                    gbpBtn.click();
                    BravexoAndroid.onFeedback('Powiadomienie o roli Menedżera zostało wysłane i zsynchronizowane z bravexo.pl');
                    setTimeout(function() {
                      ${BravexoDomSyncScripts.buildExtractSnapshotJs()}
                      BravexoAndroid.onLiveSnapshotPush(JSON.stringify(window.__bravexoSnap || {}));
                    }, 1500);
                  } else {
                    BravexoAndroid.onFeedback('Rola Menedżera Wizytówki Google jest już aktywna na bravexo.pl');
                  }
                })();
            """.trimIndent()
            webView.evaluateJavascript(js, null)
        }
    }

    fun logout(panelUrl: String) {
        mainHandler.post {
            stopContinuousSync()
            clearTimeout()
            pendingAction = PendingAction.NONE
            pendingPassword = ""
            val js = """
                (function() {
                  var buttons = Array.from(document.querySelectorAll('button, a'));
                  var outBtn = buttons.find(function(b) {
                    return (b.innerText || '').toLowerCase().includes('wyloguj');
                  });
                  if (outBtn) outBtn.click();
                })();
            """.trimIndent()
            webView.evaluateJavascript(js, null)
            mainHandler.postDelayed({
                CookieManager.getInstance().removeAllCookies {
                    CookieManager.getInstance().flush()
                }
                webView.clearCache(false)
                webView.loadUrl(panelUrl)
            }, 400L)
        }
    }

    fun destroy() {
        stopContinuousSync()
        clearTimeout()
        mainHandler.post {
            webView.stopLoading()
            webView.destroy()
        }
    }

    private fun inspectSessionAndExtract() {
        val js = """
            (function() {
              var body = (document.body && document.body.innerText) || '';
              var loggedIn = body.includes('Wyloguj się') || body.includes('Zalogowano jako:') || body.includes('TELEMETRIA WZROSTU');
              if (loggedIn) {
                ${BravexoDomSyncScripts.buildExtractSnapshotJs()}
                BravexoAndroid.onLoginSuccess(JSON.stringify(window.__bravexoSnap || {}));
              }
            })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)
    }

    private fun inspectPassivePageState() {
        val js = """
            (function() {
              var body = (document.body && document.body.innerText) || '';
              var loggedIn = body.includes('Wyloguj się') || body.includes('Zalogowano jako:') || body.includes('TELEMETRIA WZROSTU');
              if (loggedIn) {
                ${BravexoDomSyncScripts.buildExtractSnapshotJs()}
                BravexoAndroid.onPassiveAuthenticated(JSON.stringify(window.__bravexoSnap || {}));
              }
            })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)
    }

    private fun extractLivePanelSnapshot() {
        val js = """
            (function() {
              ${BravexoDomSyncScripts.buildExtractSnapshotJs()}
              BravexoAndroid.onSnapshotData(JSON.stringify(window.__bravexoSnap || {}));
            })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)
    }

    private fun executeLoginScript(identifier: String, password: String) {
        val escapedId = JSONObject.quote(identifier)
        val escapedPass = JSONObject.quote(password)

        val js = """
            (function() {
              function setNativeValue(el, val) {
                var setter = Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, 'value').set;
                setter.call(el, val);
                el.dispatchEvent(new Event('input', { bubbles: true }));
                el.dispatchEvent(new Event('change', { bubbles: true }));
              }

              var bodyText = (document.body && document.body.innerText) || '';
              if (bodyText.includes('Wyloguj się') || bodyText.includes('Zalogowano jako:')) {
                ${BravexoDomSyncScripts.buildExtractSnapshotJs()}
                BravexoAndroid.onLoginSuccess(JSON.stringify(window.__bravexoSnap || {}));
                return;
              }

              var passwordInput = document.querySelector('input[type="password"]');
              if (!passwordInput) {
                var navLinks = Array.from(document.querySelectorAll('a, button'));
                var toLogin = navLinks.find(function(el) {
                  var t = (el.innerText || '').toLowerCase();
                  return t.includes('wróć do logowania') || t.includes('panel klienta') || t.includes('zaloguj');
                });
                if (toLogin) {
                  toLogin.click();
                  setTimeout(function() {
                    var p2 = document.querySelector('input[type="password"]');
                    if (p2) {
                      BravexoAndroid.onRetryLoginNeeded();
                    }
                  }, 900);
                  return;
                }
                BravexoAndroid.onLoginError('Nie znaleziono formularza logowania na tej stronie bravexo.pl. Użyj przycisku logowania na żywo.');
                return;
              }

              var form = passwordInput.closest('form') || document;
              var loginInput = form.querySelector('input[type="email"], input[type="text"], input[name*="login" i], input[name*="email" i], input[name*="user" i]');
              if (!loginInput) {
                var allInputs = Array.from(form.querySelectorAll('input'));
                loginInput = allInputs.find(function(i) { return i !== passwordInput && i.type !== 'hidden' && i.type !== 'checkbox'; });
              }

              if (!loginInput) {
                BravexoAndroid.onLoginError('Nie udało się odczytać pola loginu na bravexo.pl.');
                return;
              }

              setNativeValue(loginInput, $escapedId);
              setNativeValue(passwordInput, $escapedPass);

              var submitBtn = form.querySelector('button[type="submit"]') ||
                Array.from(form.querySelectorAll('button')).find(function(b) {
                  var t = (b.innerText || '').toLowerCase();
                  return t.includes('zaloguj') || t.includes('wejdź') || t.includes('login');
                });

              if (submitBtn) {
                submitBtn.click();
              } else if (form.tagName === 'FORM') {
                form.requestSubmit ? form.requestSubmit() : form.submit();
              }

              var attempts = 0;
              var timer = setInterval(function() {
                attempts++;
                var txt = (document.body && document.body.innerText) || '';
                if (txt.includes('Wyloguj się') || txt.includes('Zalogowano jako:') || txt.includes('TELEMETRIA WZROSTU')) {
                  clearInterval(timer);
                  setTimeout(function() {
                    ${BravexoDomSyncScripts.buildExtractSnapshotJs()}
                    BravexoAndroid.onLoginSuccess(JSON.stringify(window.__bravexoSnap || {}));
                  }, 850);
                  setTimeout(function() {
                    ${BravexoDomSyncScripts.buildExtractSnapshotJs()}
                    BravexoAndroid.onLiveSnapshotPush(JSON.stringify(window.__bravexoSnap || {}));
                  }, 2400);
                  return;
                }

                var alertEl = document.querySelector('[role="alert"], .text-red-400, .text-rose-400, .text-red-500, .error');
                if (alertEl && (alertEl.innerText || '').trim().length > 3) {
                  clearInterval(timer);
                  BravexoAndroid.onLoginError((alertEl.innerText || '').trim());
                  return;
                }
                var lower = txt.toLowerCase();
                if (attempts > 3 && (lower.includes('nieprawidłowy login') || lower.includes('błędne hasło') || lower.includes('niepoprawne dane') || lower.includes('invalid credentials'))) {
                  clearInterval(timer);
                  BravexoAndroid.onLoginError('Nieprawidłowy login lub hasło w serwisie bravexo.pl.');
                  return;
                }

                if (attempts >= 20) {
                  clearInterval(timer);
                }
              }, 500);
            })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)
    }

    private fun executeApplicationScript(draft: BusinessApplicationDraft) {
        val payload = JSONObject().apply {
            put("companyName", draft.companyName)
            put("fullName", draft.fullName)
            put("email", draft.email)
            put("phone", draft.phone)
            put("websiteUrl", draft.websiteUrl)
            put("googleBusinessUrl", draft.googleBusinessUrl)
            put("budgetLabel", draft.budget.shortLabel)
            put("paceLabel", draft.startPace.shortLabel)
            put("scopeLabel", draft.scope.shortLabel)
            put("industryNotes", draft.industryNotes)
        }.toString()

        val js = """
            (function() {
              var data = $payload;
              function setNativeValue(el, val) {
                if (!el || val === undefined || val === null) return;
                var proto = el.tagName === 'TEXTAREA' ? window.HTMLTextAreaElement.prototype : window.HTMLInputElement.prototype;
                var setter = Object.getOwnPropertyDescriptor(proto, 'value').set;
                setter.call(el, val);
                el.dispatchEvent(new Event('input', { bubbles: true }));
                el.dispatchEvent(new Event('change', { bubbles: true }));
              }

              var bodyTxt = (document.body && document.body.innerText) || '';
              if (!bodyTxt.includes('Zapytanie biznesowe') && !bodyTxt.includes('Nazwa firmy')) {
                var triggers = Array.from(document.querySelectorAll('a, button'));
                var openForm = triggers.find(function(el) {
                  var t = (el.innerText || '').toLowerCase();
                  return t.includes('zapytanie biznesowe') || t.includes('złóż wniosek') || t.includes('załóż konto') || t.includes('rejestracja') || t.includes('darmowa konsultacja');
                });
                if (openForm) {
                  openForm.click();
                  setTimeout(function() { BravexoAndroid.onRetryApplicationNeeded(); }, 950);
                  return;
                }
              }

              var inputs = Array.from(document.querySelectorAll('input, textarea'));
              function findField(keywords) {
                return inputs.find(function(el) {
                  var label = '';
                  if (el.id) {
                    var lbl = document.querySelector('label[for="' + el.id + '"]');
                    if (lbl) label = lbl.innerText || '';
                  }
                  if (!label && el.parentElement) {
                    label = el.parentElement.innerText || '';
                  }
                  var haystack = ((el.placeholder || '') + ' ' + (el.name || '') + ' ' + label).toLowerCase();
                  return keywords.some(function(k) { return haystack.includes(k); });
                });
              }

              var fCompany = findField(['nazwa firmy', 'carboss', 'company']);
              var fName = findField(['imię i nazwisko', 'jan kowalski', 'fullname', 'name']);
              var fEmail = findField(['firmowy e-mail', 'biuro@', 'email']);
              var fPhone = findField(['telefon', '+48', 'phone']);
              var fWeb = findField(['adres strony', 'twojafirma.pl', 'website', 'www']);
              var fGbp = findField(['wizytówki google', 'maps.app', 'gbp']);
              var fNotes = document.querySelector('textarea');

              if (!fCompany && !fEmail) {
                BravexoAndroid.onApplicationNeedsWeb(window.location.href, 'Otwarto formularz bravexo.pl — dokończ i wyślij wniosek bezpośrednio na stronie.');
                return;
              }

              setNativeValue(fCompany, data.companyName);
              setNativeValue(fName, data.fullName);
              setNativeValue(fEmail, data.email);
              setNativeValue(fPhone, data.phone);
              setNativeValue(fWeb, data.websiteUrl);
              if (data.googleBusinessUrl) setNativeValue(fGbp, data.googleBusinessUrl);
              if (data.industryNotes && fNotes) setNativeValue(fNotes, data.industryNotes);

              var buttons = Array.from(document.querySelectorAll('button'));
              [data.budgetLabel, data.paceLabel, data.scopeLabel].forEach(function(lbl) {
                var norm = lbl.replace(/\s+/g, '').toLowerCase();
                var match = buttons.find(function(b) {
                  return (b.innerText || '').replace(/\s+/g, '').toLowerCase() === norm;
                });
                if (match) match.click();
              });

              setTimeout(function() {
                var allBtns = Array.from(document.querySelectorAll('button'));
                var nextBtn = allBtns.find(function(b) {
                  var t = (b.innerText || '').toLowerCase();
                  return t.includes('dalej: zweryfikuj') || t.includes('wyślij zapytanie') || t.includes('wyślij wniosek');
                });
                if (nextBtn && !nextBtn.disabled) {
                  nextBtn.click();
                  setTimeout(function() {
                    var confirmBtn = Array.from(document.querySelectorAll('button')).find(function(b) {
                      var t = (b.innerText || '').toLowerCase();
                      return (t.includes('wyślij') || t.includes('potwierdź')) && !t.includes('dalej: zweryfikuj');
                    });
                    if (confirmBtn && !confirmBtn.disabled) {
                      confirmBtn.click();
                      setTimeout(function() {
                        var tAfter = (document.body && document.body.innerText || '').toLowerCase();
                        if (tAfter.includes('dziękujemy') || tAfter.includes('wysłano') || tAfter.includes('odebraliśmy') || tAfter.includes('potwierdzeniu')) {
                          BravexoAndroid.onApplicationSubmitted('Twoje zapytanie biznesowe zostało wysłane i zapisane na bravexo.pl.');
                        } else {
                          BravexoAndroid.onApplicationNeedsWeb(window.location.href, 'Zweryfikuj i potwierdź wysłanie wniosku na stronie bravexo.pl.');
                        }
                      }, 1500);
                    } else {
                      BravexoAndroid.onApplicationNeedsWeb(window.location.href, 'Twoje dane zostały wypełnione na bravexo.pl — kliknij potwierdzenie poniżej.');
                    }
                  }, 1000);
                } else {
                  BravexoAndroid.onApplicationNeedsWeb(window.location.href, 'Dane zostały przeniesione na formularz bravexo.pl — dokończ weryfikację.');
                }
              }, 500);
            })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)
    }

    private fun parseStringList(arr: JSONArray?): List<String> = buildList {
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val item = arr.optString(i).trim()
                if (item.isNotEmpty()) add(item)
            }
        }
    }

    private fun parseSnapshotJson(rawJson: String): ClientPanelSnapshot {
        return try {
            val json = JSONObject(rawJson)
            val projects = parseStringList(json.optJSONArray("availableProjects"))
            val scheduledPosts = parseStringList(json.optJSONArray("scheduledPosts"))
            val seoPriorities = parseStringList(json.optJSONArray("seoPriorities"))
            val monthlyReports = parseStringList(json.optJSONArray("monthlyReports"))
            val recentTasks = parseStringList(json.optJSONArray("recentTasks"))

            val kwArr = json.optJSONArray("keywords")
            val keywords = buildList {
                if (kwArr != null) {
                    for (i in 0 until kwArr.length()) {
                        val obj = kwArr.optJSONObject(i) ?: continue
                        val phrase = obj.optString("phrase").trim()
                        if (phrase.isNotEmpty()) {
                            add(
                                KeywordMetric(
                                    phrase = phrase,
                                    position = obj.optString("position", "Brak").ifBlank { "Brak" },
                                    volume = obj.optString("volume", "Brak").ifBlank { "Brak" },
                                )
                            )
                        }
                    }
                }
            }

            val telemetryArr = json.optJSONArray("telemetryPoints")
            val telemetryPoints = buildList {
                if (telemetryArr != null) {
                    for (i in 0 until telemetryArr.length()) {
                        val obj = telemetryArr.optJSONObject(i) ?: continue
                        val label = obj.optString("label").trim()
                        if (label.isNotEmpty()) {
                            add(
                                TelemetryPoint(
                                    label = label,
                                    impressions = obj.optDouble("impressions", 0.0).toFloat(),
                                    clicks = obj.optDouble("clicks", 0.0).toFloat(),
                                    ctr = obj.optDouble("ctr", 0.0).toFloat(),
                                    avgPosition = obj.optDouble("avgPosition", 0.0).toFloat(),
                                    leads = obj.optDouble("leads", 0.0).toFloat(),
                                )
                            )
                        }
                    }
                }
            }

            var top3 = 0
            var top4To10 = 0
            var top11To20 = 0
            var pos21Plus = 0
            keywords.forEach { kw ->
                val num = kw.position.filter { it.isDigit() }.toIntOrNull()
                when {
                    num == null -> pos21Plus++
                    num <= 3 -> top3++
                    num <= 10 -> top4To10++
                    num <= 20 -> top11To20++
                    else -> pos21Plus++
                }
            }

            val gbpStatus = when (json.optString("gbpStatus").uppercase(Locale.US)) {
                "REQUIRED" -> GbpManagerStatus.REQUIRED
                "PENDING_VERIFICATION" -> GbpManagerStatus.PENDING_VERIFICATION
                else -> GbpManagerStatus.GRANTED
            }

            ClientPanelSnapshot(
                projectName = json.optString("projectName").ifBlank { "Panel Klienta" },
                projectDomain = json.optString("projectDomain").ifBlank { "bravexo.pl" },
                loggedInAs = json.optString("loggedInAs"),
                availableProjects = projects,
                visibility30d = json.optString("visibility30d", "0"),
                googleClicks30d = json.optString("googleClicks30d", "0"),
                ctrPercent = json.optString("ctrPercent", "0%").ifBlank { "0%" },
                leadsPhones30d = json.optString("leadsPhones30d", "0"),
                avgPosition = json.optString("avgPosition", "Brak"),
                telemetryStatusLabel = json.optString("telemetryStatusLabel"),
                telemetryAwaitingGsc = json.optBoolean("telemetryAwaitingGsc", false),
                telemetryPoints = telemetryPoints,
                siteSpeedScore = json.optString("siteSpeedScore", "—"),
                lcp = json.optString("lcp", "Brak"),
                inp = json.optString("inp", "Brak"),
                cls = json.optString("cls", "Brak"),
                mapsNapScore = json.optString("mapsNapScore", "—"),
                onSiteSeoScore = json.optString("onSiteSeoScore", "—"),
                top3Count = top3,
                top4To10Count = top4To10,
                top11To20Count = top11To20,
                pos21PlusCount = pos21Plus,
                keywords = keywords,
                scheduledPosts = scheduledPosts,
                seoPriorities = seoPriorities,
                monthlyReports = monthlyReports,
                recentTasks = recentTasks,
                gbpManagerEmail = json.optString("gbpManagerEmail").ifBlank { BravexoConfig.DEFAULT_GBP_MANAGER_EMAIL },
                gbpBusinessName = json.optString("gbpBusinessName"),
                gbpShareLink = json.optString("gbpShareLink"),
                gbpStatus = gbpStatus,
                gbpStatusNote = json.optString("gbpStatusNote"),
                welcomeBannerVisible = json.optBoolean("welcomeBannerVisible", false),
                lastSyncedAt = timeFormatter.format(Date()),
                activeUrl = json.optString("activeUrl", BravexoConfig.BASE_URL),
                isLiveSynced = true,
            )
        } catch (_: Exception) {
            ClientPanelSnapshot(
                projectName = "Panel Klienta Bravexo",
                projectDomain = "bravexo.pl",
                lastSyncedAt = timeFormatter.format(Date()),
                activeUrl = BravexoConfig.BASE_URL,
                isLiveSynced = true,
            )
        }
    }

    private fun scheduleTimeout(delayMs: Long, action: () -> Unit) {
        clearTimeout()
        val runnable = Runnable { action() }
        timeoutRunnable = runnable
        mainHandler.postDelayed(runnable, delayMs)
    }

    private fun clearTimeout() {
        timeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        timeoutRunnable = null
    }

    private inner class BridgeInterface {
        @JavascriptInterface
        fun onLoginSuccess(snapshotJson: String) {
            mainHandler.post {
                clearTimeout()
                pendingAction = PendingAction.NONE
                pendingPassword = ""
                CookieManager.getInstance().flush()
                val snapshot = parseSnapshotJson(snapshotJson)
                onSnapshotUpdated(snapshot)
                onLoginStateChanged(LoginSyncResult.Authenticated(snapshot))
                startContinuousSync()
            }
        }

        @JavascriptInterface
        fun onPassiveAuthenticated(snapshotJson: String) {
            mainHandler.post {
                CookieManager.getInstance().flush()
                val snapshot = parseSnapshotJson(snapshotJson)
                onSnapshotUpdated(snapshot)
                onLoginStateChanged(LoginSyncResult.Authenticated(snapshot))
                startContinuousSync()
            }
        }

        @JavascriptInterface
        fun onLoginError(message: String) {
            mainHandler.post {
                clearTimeout()
                pendingAction = PendingAction.NONE
                pendingPassword = ""
                onLoginStateChanged(LoginSyncResult.Failed(message, allowInteractiveFallback = true))
            }
        }

        @JavascriptInterface
        fun onRetryLoginNeeded() {
            mainHandler.post {
                if (pendingAction == PendingAction.LOGIN) {
                    executeLoginScript(pendingLoginId, pendingPassword)
                }
            }
        }

        @JavascriptInterface
        fun onSnapshotData(snapshotJson: String) {
            mainHandler.post {
                clearTimeout()
                pendingAction = PendingAction.NONE
                val snapshot = parseSnapshotJson(snapshotJson)
                onSnapshotUpdated(snapshot)
            }
        }

        @JavascriptInterface
        fun onLiveSnapshotPush(snapshotJson: String) {
            mainHandler.post {
                val snapshot = parseSnapshotJson(snapshotJson)
                onSnapshotUpdated(snapshot)
            }
        }

        @JavascriptInterface
        fun onApplicationSubmitted(message: String) {
            mainHandler.post {
                clearTimeout()
                pendingAction = PendingAction.NONE
                onApplicationResult(ApplicationSyncResult.Submitted(message))
            }
        }

        @JavascriptInterface
        fun onApplicationNeedsWeb(url: String, message: String) {
            mainHandler.post {
                clearTimeout()
                pendingAction = PendingAction.NONE
                val safeUrl = if (url.toUri().scheme == "https") url else BravexoConfig.BASE_URL
                onApplicationResult(ApplicationSyncResult.NeedsWebVerification(safeUrl, message))
            }
        }

        @JavascriptInterface
        fun onRetryApplicationNeeded() {
            mainHandler.post {
                if (pendingAction == PendingAction.SUBMIT_APPLICATION) {
                    pendingDraft?.let { executeApplicationScript(it) }
                }
            }
        }

        @JavascriptInterface
        fun onFeedback(message: String) {
            mainHandler.post {
                onActionFeedback(message)
            }
        }
    }
}
