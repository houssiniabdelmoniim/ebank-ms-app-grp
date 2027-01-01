<#macro registrationLayout bodyClass="" displayInfo=false displayMessage=true displayRequiredFields=false>
<!DOCTYPE html>
<html lang="${lang}">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <meta name="robots" content="noindex, nofollow">
  <title>${title!}</title>
  <link rel="icon" type="image/svg+xml" href="${url.resourcesPath}/img/favicon.svg">
  <link rel="preload" as="font" type="font/woff2" href="${url.resourcesPath}/fonts/geist.woff2" crossorigin>
  <link rel="stylesheet" href="${url.resourcesPath}/css/login.css">
  <script type="importmap">
    { "imports": { "rfc4648": "${url.resourcesCommonPath}/vendor/rfc4648/rfc4648.js" } }
  </script>
  <script type="module" src="${url.resourcesPath}/js/login.js"></script>
  <#if scripts??>
    <#list scripts as script>
      <script src="${script}"></script>
    </#list>
  </#if>
  <script type="module">
    <#outputformat "JavaScript">
    import { startSessionPolling, checkAuthSession } from ${(url.resourcesPath + "/js/authChecker.js")?c};

    startSessionPolling(${url.ssoLoginInOtherTabsUrl?c});
    <#if authenticationSession??>
    checkAuthSession(${authenticationSession.authSessionIdHash?c});
    </#if>
    </#outputformat>
  </script>
</head>
<body class="${bodyClass}" data-page-id="login-${pageId}">
  <canvas id="ribbon" aria-hidden="true"></canvas>

  <header class="wrap">
    <img src="${url.resourcesPath}/img/logo.svg" width="118" height="40" alt="ebank">
  </header>

  <main class="wrap">
    <section>
      <h1><#nested "header"></h1>

      <#if auth?has_content && auth.showUsername() && !auth.showResetCredentials()>
        <#nested "show-username">
        <p class="account">
          ${auth.attemptedUsername}
          <a id="reset-login" href="${url.loginRestartFlowUrl}">${msg("restartLoginTooltip")}</a>
        </p>
      </#if>

      <#if displayMessage && message?has_content && (message.type != 'warning' || !isAppInitiatedAction??)>
        <p class="alert alert-${message.type}" role="alert">${kcSanitize(message.summary)?no_esc}</p>
      </#if>

      <#nested "form">

      <#if auth?has_content && auth.showTryAnotherWayLink()>
        <form id="kc-select-try-another-way-form" action="${url.loginAction}" method="post">
          <button class="link" name="tryAnotherWay" value="on">${msg("doTryAnotherWay")}</button>
        </form>
      </#if>

      <#nested "socialProviders">

      <#if displayInfo>
        <div class="info"><#nested "info"></div>
      </#if>
    </section>

    <div class="scene" aria-hidden="true">
      <div class="tilt">
        <div class="card">
          <div class="side front">
            <canvas id="silk"></canvas>
            <div class="text">
              <div class="line">
                <img src="${url.resourcesPath}/img/logo-white.svg" width="95" height="32" alt="">
                <svg width="46" height="36" viewBox="0 0 46 36" fill="none" stroke="#B99B62">
                  <rect x=".5" y=".5" width="45" height="35" rx="7" fill="#F1E3C4" />
                  <path d="M0 12H15V24H0M46 12H31V24H46M15 0V36M31 0V36M15 18H31" />
                </svg>
              </div>
              <p id="owner">Votre compte</p>
            </div>
          </div>
          <div class="side back">
            <div class="stripe"></div>
            <p>${msg("password")}</p>
            <p id="dots"></p>
          </div>
        </div>
      </div>
    </div>
  </main>
</body>
</html>
</#macro>
