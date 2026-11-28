# ZAP Scanning Report

ZAP by [Checkmarx](https://checkmarx.com/).


## Summary of Alerts

| Risk Level | Number of Alerts |
| --- | --- |
| High | 0 |
| Medium | 3 |
| Low | 1 |
| Informational | 2 |




## Insights

| Level | Reason | Site | Description | Statistic |
| --- | --- | --- | --- | --- |
| Info | Informational | http://host.docker.internal:8080 | Percentage of responses with status code 2xx | 95 % |
| Info | Informational | http://host.docker.internal:8080 | Percentage of responses with status code 4xx | 4 % |
| Info | Informational | http://host.docker.internal:8080 | Percentage of endpoints with content type application/json | 95 % |
| Info | Informational | http://host.docker.internal:8080 | Percentage of endpoints with content type text/html | 2 % |
| Info | Informational | http://host.docker.internal:8080 | Percentage of endpoints with method GET | 57 % |
| Info | Informational | http://host.docker.internal:8080 | Percentage of endpoints with method POST | 42 % |
| Info | Informational | http://host.docker.internal:8080 | Count of total endpoints | 42    |
| Info | Informational | http://host.docker.internal:8080 | Percentage of slow responses | 4 % |
| Info | Informational | http://host.docker.internal:8090 | Percentage of responses with status code 2xx | 62 % |
| Info | Informational | http://host.docker.internal:8090 | Percentage of responses with status code 3xx | 37 % |
| Info | Informational | http://host.docker.internal:8090 | Percentage of endpoints with content type application/json | 25 % |
| Info | Informational | http://host.docker.internal:8090 | Percentage of endpoints with content type text/html | 37 % |
| Info | Informational | http://host.docker.internal:8090 | Percentage of endpoints with method GET | 50 % |
| Info | Informational | http://host.docker.internal:8090 | Percentage of endpoints with method POST | 50 % |
| Info | Informational | http://host.docker.internal:8090 | Count of total endpoints | 8    |







## Alerts

| Name | Risk Level | Number of Instances |
| --- | --- | --- |
| Absence of Anti-CSRF Tokens | Medium | 3 |
| Content Security Policy (CSP) Header Not Set | Medium | 4 |
| Missing Anti-clickjacking Header | Medium | 3 |
| X-Content-Type-Options Header Missing | Low | 5 |
| Session Management Response Identified | Informational | 6 |
| User Controllable HTML Element Attribute (Potential XSS) | Informational | 15 |




## Alert Detail



### [ Absence of Anti-CSRF Tokens ](https://www.zaproxy.org/docs/alerts/10202/)



##### Medium (Low)

### Description

No Anti-CSRF tokens were found in a HTML submission form.
A cross-site request forgery is an attack that involves forcing a victim to send an HTTP request to a target destination without their knowledge or intent in order to perform an action as the victim. The underlying cause is application functionality using predictable URL/form actions in a repeatable way. The nature of the attack is that CSRF exploits the trust that a web site has for a user. By contrast, cross-site scripting (XSS) exploits the trust that a user has for a web site. Like XSS, CSRF attacks are not necessarily cross-site, but they can be. Cross-site request forgery is also known as CSRF, XSRF, one-click attack, session riding, confused deputy, and sea surf.

CSRF attacks are effective in a number of situations, including:
    * The victim has an active session on the target site.
    * The victim is authenticated via HTTP auth on the target site.
    * The victim is on the same local network as the target site.

CSRF has primarily been used to perform an action against a target site using the victim's privileges, but recent techniques have been discovered to disclose information by gaining access to the response. The risk of information disclosure is dramatically increased when the target site is vulnerable to XSS, because XSS can be used as a platform for CSRF, allowing the attack to operate within the bounds of the same-origin policy.

* URL: http://host.docker.internal:8090/ob/0901/oauth/authorize%3Fclient_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=cf901a77-139e-4ad6-a25d-bd1410557165&scope=saldos:leer%2520movimientos:leer%2520debito:tdc&login_hint=V18072448
  * Node Name: `http://host.docker.internal:8090/ob/0901/oauth/authorize (client_id,login_hint,redirect_uri,scope,state)`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `<form method="post" action="/ob/0901/oauth/authorize">`
  * Other Info: `No known Anti-CSRF token [anticsrf, CSRFToken, __RequestVerificationToken, csrfmiddlewaretoken, authenticity_token, OWASP_CSRFTOKEN, anoncsrf, csrf_token, _csrf, _csrfSecret, __csrf_magic, CSRF, _token, _csrf_token, _csrfToken] was found in the following HTML form: [Form 1: "cedula" "clave" "client_id" "redirect_uri" "scope" "state" "usuario" ].`
* URL: http://host.docker.internal:8090/ob/0902/oauth/authorize%3Fclient_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=53e7c6ac-418c-46aa-ad87-dfbcb3352bac&scope=saldos:leer%2520movimientos:leer%2520debito:tdc&login_hint=V18072448
  * Node Name: `http://host.docker.internal:8090/ob/0902/oauth/authorize (client_id,login_hint,redirect_uri,scope,state)`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `<form method="post" action="/ob/0902/oauth/authorize">`
  * Other Info: `No known Anti-CSRF token [anticsrf, CSRFToken, __RequestVerificationToken, csrfmiddlewaretoken, authenticity_token, OWASP_CSRFTOKEN, anoncsrf, csrf_token, _csrf, _csrfSecret, __csrf_magic, CSRF, _token, _csrf_token, _csrfToken] was found in the following HTML form: [Form 1: "cedula" "clave" "client_id" "redirect_uri" "scope" "state" "usuario" ].`
* URL: http://host.docker.internal:8090/ob/C001/oauth/authorize%3Fclient_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=71e00578-1378-493a-82f0-3e2b64d49177&scope=saldos:leer%2520movimientos:leer&login_hint=V18072448
  * Node Name: `http://host.docker.internal:8090/ob/C001/oauth/authorize (client_id,login_hint,redirect_uri,scope,state)`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `<form method="post" action="/ob/C001/oauth/authorize">`
  * Other Info: `No known Anti-CSRF token [anticsrf, CSRFToken, __RequestVerificationToken, csrfmiddlewaretoken, authenticity_token, OWASP_CSRFTOKEN, anoncsrf, csrf_token, _csrf, _csrfSecret, __csrf_magic, CSRF, _token, _csrf_token, _csrfToken] was found in the following HTML form: [Form 1: "cedula" "clave" "client_id" "redirect_uri" "scope" "state" "usuario" ].`


Instances: 3

### Solution

Phase: Architecture and Design
Use a vetted library or framework that does not allow this weakness to occur or provides constructs that make this weakness easier to avoid.
For example, use anti-CSRF packages such as the OWASP CSRFGuard.

Phase: Implementation
Ensure that your application is free of cross-site scripting issues, because most CSRF defenses can be bypassed using attacker-controlled script.

Phase: Architecture and Design
Generate a unique nonce for each form, place the nonce into the form, and verify the nonce upon receipt of the form. Be sure that the nonce is not predictable (CWE-330).
Note that this can be bypassed using XSS.

Identify especially dangerous operations. When the user performs a dangerous operation, send a separate confirmation request to ensure that the user intended to perform that operation.
Note that this can be bypassed using XSS.

Use the ESAPI Session Management control.
This control includes a component for CSRF.

Do not use the GET method for any request that triggers a state change.

Phase: Implementation
Check the HTTP Referer header to see if the request originated from an expected page. This could break legitimate functionality, because users or proxies may have disabled sending the Referer for privacy reasons.

### Reference


* [ https://cheatsheetseries.owasp.org/cheatsheets/Cross-Site_Request_Forgery_Prevention_Cheat_Sheet.html ](https://cheatsheetseries.owasp.org/cheatsheets/Cross-Site_Request_Forgery_Prevention_Cheat_Sheet.html)
* [ https://cwe.mitre.org/data/definitions/352.html ](https://cwe.mitre.org/data/definitions/352.html)


#### CWE Id: [ 352 ](https://cwe.mitre.org/data/definitions/352.html)


#### WASC Id: 9

#### Source ID: 3

### [ Content Security Policy (CSP) Header Not Set ](https://www.zaproxy.org/docs/alerts/10038/)



##### Medium (High)

### Description

Content Security Policy (CSP) is an added layer of security that helps to detect and mitigate certain types of attacks, including Cross Site Scripting (XSS) and data injection attacks. These attacks are used for everything from data theft to site defacement or distribution of malware. CSP provides a set of standard HTTP headers that allow website owners to declare approved sources of content that browsers should be allowed to load on that page — covered types are JavaScript, CSS, HTML frames, fonts, images and embeddable objects such as Java applets, ActiveX, audio and video files.

* URL: http://host.docker.internal:8080/api/v1/consentimientos/callback%3Fcode=cd_7e75cde077e9d18c7affcf1d45058a35&state=cf901a77-139e-4ad6-a25d-bd1410557165
  * Node Name: `http://host.docker.internal:8080/api/v1/consentimientos/callback (code,state)`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: ``
  * Other Info: ``
* URL: http://host.docker.internal:8090/ob/0901/oauth/authorize%3Fclient_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=cf901a77-139e-4ad6-a25d-bd1410557165&scope=saldos:leer%2520movimientos:leer%2520debito:tdc&login_hint=V18072448
  * Node Name: `http://host.docker.internal:8090/ob/0901/oauth/authorize (client_id,login_hint,redirect_uri,scope,state)`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: ``
  * Other Info: ``
* URL: http://host.docker.internal:8090/ob/0902/oauth/authorize%3Fclient_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=53e7c6ac-418c-46aa-ad87-dfbcb3352bac&scope=saldos:leer%2520movimientos:leer%2520debito:tdc&login_hint=V18072448
  * Node Name: `http://host.docker.internal:8090/ob/0902/oauth/authorize (client_id,login_hint,redirect_uri,scope,state)`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: ``
  * Other Info: ``
* URL: http://host.docker.internal:8090/ob/C001/oauth/authorize%3Fclient_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=71e00578-1378-493a-82f0-3e2b64d49177&scope=saldos:leer%2520movimientos:leer&login_hint=V18072448
  * Node Name: `http://host.docker.internal:8090/ob/C001/oauth/authorize (client_id,login_hint,redirect_uri,scope,state)`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: ``
  * Other Info: ``


Instances: 4

### Solution

Ensure that your web server, application server, load balancer, etc. is configured to set the Content-Security-Policy header.

### Reference


* [ https://developer.mozilla.org/en-US/docs/Web/HTTP/Guides/CSP ](https://developer.mozilla.org/en-US/docs/Web/HTTP/Guides/CSP)
* [ https://cheatsheetseries.owasp.org/cheatsheets/Content_Security_Policy_Cheat_Sheet.html ](https://cheatsheetseries.owasp.org/cheatsheets/Content_Security_Policy_Cheat_Sheet.html)
* [ https://www.w3.org/TR/CSP/ ](https://www.w3.org/TR/CSP/)
* [ https://w3c.github.io/webappsec-csp/ ](https://w3c.github.io/webappsec-csp/)
* [ https://web.dev/articles/csp ](https://web.dev/articles/csp)
* [ https://caniuse.com/#feat=contentsecuritypolicy ](https://caniuse.com/#feat=contentsecuritypolicy)
* [ https://content-security-policy.com/ ](https://content-security-policy.com/)


#### CWE Id: [ 693 ](https://cwe.mitre.org/data/definitions/693.html)


#### WASC Id: 15

#### Source ID: 3

### [ Missing Anti-clickjacking Header ](https://www.zaproxy.org/docs/alerts/10020/)



##### Medium (Medium)

### Description

The response does not protect against 'ClickJacking' attacks. It should include either Content-Security-Policy with 'frame-ancestors' directive or X-Frame-Options.

* URL: http://host.docker.internal:8090/ob/0901/oauth/authorize%3Fclient_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=cf901a77-139e-4ad6-a25d-bd1410557165&scope=saldos:leer%2520movimientos:leer%2520debito:tdc&login_hint=V18072448
  * Node Name: `http://host.docker.internal:8090/ob/0901/oauth/authorize (client_id,login_hint,redirect_uri,scope,state)`
  * Method: `GET`
  * Parameter: `x-frame-options`
  * Attack: ``
  * Evidence: ``
  * Other Info: ``
* URL: http://host.docker.internal:8090/ob/0902/oauth/authorize%3Fclient_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=53e7c6ac-418c-46aa-ad87-dfbcb3352bac&scope=saldos:leer%2520movimientos:leer%2520debito:tdc&login_hint=V18072448
  * Node Name: `http://host.docker.internal:8090/ob/0902/oauth/authorize (client_id,login_hint,redirect_uri,scope,state)`
  * Method: `GET`
  * Parameter: `x-frame-options`
  * Attack: ``
  * Evidence: ``
  * Other Info: ``
* URL: http://host.docker.internal:8090/ob/C001/oauth/authorize%3Fclient_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=71e00578-1378-493a-82f0-3e2b64d49177&scope=saldos:leer%2520movimientos:leer&login_hint=V18072448
  * Node Name: `http://host.docker.internal:8090/ob/C001/oauth/authorize (client_id,login_hint,redirect_uri,scope,state)`
  * Method: `GET`
  * Parameter: `x-frame-options`
  * Attack: ``
  * Evidence: ``
  * Other Info: ``


Instances: 3

### Solution

Modern Web browsers support the Content-Security-Policy and X-Frame-Options HTTP headers. Ensure one of them is set on all web pages returned by your site/app.
If you expect the page to be framed only by pages on your server (e.g. it's part of a FRAMESET) then you'll want to use SAMEORIGIN, otherwise if you never expect the page to be framed, you should use DENY. Alternatively consider implementing Content Security Policy's "frame-ancestors" directive.

### Reference


* [ https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Headers/X-Frame-Options ](https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Headers/X-Frame-Options)


#### CWE Id: [ 1021 ](https://cwe.mitre.org/data/definitions/1021.html)


#### WASC Id: 15

#### Source ID: 3

### [ X-Content-Type-Options Header Missing ](https://www.zaproxy.org/docs/alerts/10021/)



##### Low (Medium)

### Description

The Anti-MIME-Sniffing header X-Content-Type-Options was not set to 'nosniff'. This allows older versions of Internet Explorer and Chrome to perform MIME-sniffing on the response body, potentially causing the response body to be interpreted and displayed as a content type other than the declared content type. Current (early 2014) and legacy versions of Firefox will use the declared content type (if one is set), rather than performing MIME-sniffing.

* URL: http://host.docker.internal:8090/bcv/tasas/hoy%3Fmoneda=USD
  * Node Name: `http://host.docker.internal:8090/bcv/tasas/hoy (moneda)`
  * Method: `GET`
  * Parameter: `x-content-type-options`
  * Attack: ``
  * Evidence: ``
  * Other Info: `This issue still applies to error type pages (401, 403, 500, etc.) as those pages are often still affected by injection issues, in which case there is still concern for browsers sniffing pages away from their actual content type.
At "High" threshold this scan rule will not alert on client or server error responses.`
* URL: http://host.docker.internal:8090/ob/0901/oauth/authorize%3Fclient_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=cf901a77-139e-4ad6-a25d-bd1410557165&scope=saldos:leer%2520movimientos:leer%2520debito:tdc&login_hint=V18072448
  * Node Name: `http://host.docker.internal:8090/ob/0901/oauth/authorize (client_id,login_hint,redirect_uri,scope,state)`
  * Method: `GET`
  * Parameter: `x-content-type-options`
  * Attack: ``
  * Evidence: ``
  * Other Info: `This issue still applies to error type pages (401, 403, 500, etc.) as those pages are often still affected by injection issues, in which case there is still concern for browsers sniffing pages away from their actual content type.
At "High" threshold this scan rule will not alert on client or server error responses.`
* URL: http://host.docker.internal:8090/ob/0902/oauth/authorize%3Fclient_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=53e7c6ac-418c-46aa-ad87-dfbcb3352bac&scope=saldos:leer%2520movimientos:leer%2520debito:tdc&login_hint=V18072448
  * Node Name: `http://host.docker.internal:8090/ob/0902/oauth/authorize (client_id,login_hint,redirect_uri,scope,state)`
  * Method: `GET`
  * Parameter: `x-content-type-options`
  * Attack: ``
  * Evidence: ``
  * Other Info: `This issue still applies to error type pages (401, 403, 500, etc.) as those pages are often still affected by injection issues, in which case there is still concern for browsers sniffing pages away from their actual content type.
At "High" threshold this scan rule will not alert on client or server error responses.`
* URL: http://host.docker.internal:8090/ob/C001/oauth/authorize%3Fclient_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=71e00578-1378-493a-82f0-3e2b64d49177&scope=saldos:leer%2520movimientos:leer&login_hint=V18072448
  * Node Name: `http://host.docker.internal:8090/ob/C001/oauth/authorize (client_id,login_hint,redirect_uri,scope,state)`
  * Method: `GET`
  * Parameter: `x-content-type-options`
  * Attack: ``
  * Evidence: ``
  * Other Info: `This issue still applies to error type pages (401, 403, 500, etc.) as those pages are often still affected by injection issues, in which case there is still concern for browsers sniffing pages away from their actual content type.
At "High" threshold this scan rule will not alert on client or server error responses.`
* URL: http://host.docker.internal:8090/simulador/ob/0901/movimientos
  * Node Name: `http://host.docker.internal:8090/simulador/ob/0901/movimientos ()({cedula,naturaleza,montoCts,descripcion,clasificacion})`
  * Method: `POST`
  * Parameter: `x-content-type-options`
  * Attack: ``
  * Evidence: ``
  * Other Info: `This issue still applies to error type pages (401, 403, 500, etc.) as those pages are often still affected by injection issues, in which case there is still concern for browsers sniffing pages away from their actual content type.
At "High" threshold this scan rule will not alert on client or server error responses.`


Instances: 5

### Solution

Ensure that the application/web server sets the Content-Type header appropriately, and that it sets the X-Content-Type-Options header to 'nosniff' for all web pages.
If possible, ensure that the end user uses a standards-compliant and modern web browser that does not perform MIME-sniffing at all, or that can be directed by the web application/web server to not perform MIME-sniffing.

### Reference


* [ https://learn.microsoft.com/en-us/previous-versions/windows/internet-explorer/ie-developer/compatibility/gg622941(v=vs.85) ](https://learn.microsoft.com/en-us/previous-versions/windows/internet-explorer/ie-developer/compatibility/gg622941(v=vs.85))
* [ https://owasp.org/www-community/Security_Headers ](https://owasp.org/www-community/Security_Headers)


#### CWE Id: [ 693 ](https://cwe.mitre.org/data/definitions/693.html)


#### WASC Id: 15

#### Source ID: 3

### [ Session Management Response Identified ](https://www.zaproxy.org/docs/alerts/10112/)



##### Informational (Medium)

### Description

The given response has been identified as containing a session management token. The 'Other Info' field contains a set of header tokens that can be used in the Header Based Session Management Method. If the request is in a context which has a Session Management Method set to "Auto-Detect" then this rule will change the session management to use the tokens identified.

* URL: http://host.docker.internal:8080/api/v1/auth/login
  * Node Name: `http://host.docker.internal:8080/api/v1/auth/login ()({nacionalidadDoc,cedula,pin,huellaDispositivo,plataforma,modelo})`
  * Method: `POST`
  * Parameter: `accessToken`
  * Attack: ``
  * Evidence: `accessToken`
  * Other Info: `json:accessToken`
* URL: http://host.docker.internal:8080/api/v1/auth/registro
  * Node Name: `http://host.docker.internal:8080/api/v1/auth/registro ()({nacionalidadDoc,cedula,primerNombre,primerApellido,fechaNacimiento,correo,telefonoMovil,pin,dispositivo:{huella,plataforma,modelo}})`
  * Method: `POST`
  * Parameter: `accessToken`
  * Attack: ``
  * Evidence: `accessToken`
  * Other Info: `json:accessToken`
* URL: http://host.docker.internal:8080/api/v1/backoffice/auth/login
  * Node Name: `http://host.docker.internal:8080/api/v1/backoffice/auth/login ()({correoCorporativo,clave})`
  * Method: `POST`
  * Parameter: `accessToken`
  * Attack: ``
  * Evidence: `accessToken`
  * Other Info: `json:accessToken`
* URL: http://host.docker.internal:8080/api/v1/auth/login
  * Node Name: `http://host.docker.internal:8080/api/v1/auth/login ()({nacionalidadDoc,cedula,pin,huellaDispositivo,plataforma,modelo})`
  * Method: `POST`
  * Parameter: `accessToken`
  * Attack: ``
  * Evidence: `accessToken`
  * Other Info: `json:accessToken`
* URL: http://host.docker.internal:8080/api/v1/auth/registro
  * Node Name: `http://host.docker.internal:8080/api/v1/auth/registro ()({nacionalidadDoc,cedula,primerNombre,primerApellido,fechaNacimiento,correo,telefonoMovil,pin,dispositivo:{huella,plataforma,modelo}})`
  * Method: `POST`
  * Parameter: `accessToken`
  * Attack: ``
  * Evidence: `accessToken`
  * Other Info: `json:accessToken`
* URL: http://host.docker.internal:8080/api/v1/backoffice/auth/login
  * Node Name: `http://host.docker.internal:8080/api/v1/backoffice/auth/login ()({correoCorporativo,clave})`
  * Method: `POST`
  * Parameter: `accessToken`
  * Attack: ``
  * Evidence: `accessToken`
  * Other Info: `json:accessToken`


Instances: 6

### Solution

This is an informational alert rather than a vulnerability and so there is nothing to fix.

### Reference


* [ https://www.zaproxy.org/docs/desktop/addons/authentication-helper/session-mgmt-id/ ](https://www.zaproxy.org/docs/desktop/addons/authentication-helper/session-mgmt-id/)



#### Source ID: 3

### [ User Controllable HTML Element Attribute (Potential XSS) ](https://www.zaproxy.org/docs/alerts/10031/)



##### Informational (Low)

### Description

This check looks at user-supplied input in query string parameters and POST data to identify where certain HTML attribute values might be controlled. This provides hot-spot detection for XSS (cross-site scripting) that will require further review by a security analyst to determine exploitability.

* URL: http://host.docker.internal:8090/ob/0901/oauth/authorize%3Fclient_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=cf901a77-139e-4ad6-a25d-bd1410557165&scope=saldos:leer%2520movimientos:leer%2520debito:tdc&login_hint=V18072448
  * Node Name: `http://host.docker.internal:8090/ob/0901/oauth/authorize (client_id,login_hint,redirect_uri,scope,state)`
  * Method: `GET`
  * Parameter: `client_id`
  * Attack: ``
  * Evidence: ``
  * Other Info: `User-controlled HTML attribute values were found. Try injecting special characters to see if XSS might be possible. The page at the following URL:

http://host.docker.internal:8090/ob/0901/oauth/authorize?client_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=cf901a77-139e-4ad6-a25d-bd1410557165&scope=saldos:leer%20movimientos:leer%20debito:tdc&login_hint=V18072448

appears to include user input in:
a(n) [input] tag [value] attribute

The user input found was:
client_id=ahorra-mas

The user-controlled value was:
ahorra-mas`
* URL: http://host.docker.internal:8090/ob/0901/oauth/authorize%3Fclient_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=cf901a77-139e-4ad6-a25d-bd1410557165&scope=saldos:leer%2520movimientos:leer%2520debito:tdc&login_hint=V18072448
  * Node Name: `http://host.docker.internal:8090/ob/0901/oauth/authorize (client_id,login_hint,redirect_uri,scope,state)`
  * Method: `GET`
  * Parameter: `login_hint`
  * Attack: ``
  * Evidence: ``
  * Other Info: `User-controlled HTML attribute values were found. Try injecting special characters to see if XSS might be possible. The page at the following URL:

http://host.docker.internal:8090/ob/0901/oauth/authorize?client_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=cf901a77-139e-4ad6-a25d-bd1410557165&scope=saldos:leer%20movimientos:leer%20debito:tdc&login_hint=V18072448

appears to include user input in:
a(n) [input] tag [value] attribute

The user input found was:
login_hint=V18072448

The user-controlled value was:
v18072448`
* URL: http://host.docker.internal:8090/ob/0901/oauth/authorize%3Fclient_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=cf901a77-139e-4ad6-a25d-bd1410557165&scope=saldos:leer%2520movimientos:leer%2520debito:tdc&login_hint=V18072448
  * Node Name: `http://host.docker.internal:8090/ob/0901/oauth/authorize (client_id,login_hint,redirect_uri,scope,state)`
  * Method: `GET`
  * Parameter: `redirect_uri`
  * Attack: ``
  * Evidence: ``
  * Other Info: `User-controlled HTML attribute values were found. Try injecting special characters to see if XSS might be possible. The page at the following URL:

http://host.docker.internal:8090/ob/0901/oauth/authorize?client_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=cf901a77-139e-4ad6-a25d-bd1410557165&scope=saldos:leer%20movimientos:leer%20debito:tdc&login_hint=V18072448

appears to include user input in:
a(n) [input] tag [value] attribute

The user input found was:
redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback

The user-controlled value was:
http://host.docker.internal:8080/api/v1/consentimientos/callback`
* URL: http://host.docker.internal:8090/ob/0901/oauth/authorize%3Fclient_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=cf901a77-139e-4ad6-a25d-bd1410557165&scope=saldos:leer%2520movimientos:leer%2520debito:tdc&login_hint=V18072448
  * Node Name: `http://host.docker.internal:8090/ob/0901/oauth/authorize (client_id,login_hint,redirect_uri,scope,state)`
  * Method: `GET`
  * Parameter: `scope`
  * Attack: ``
  * Evidence: ``
  * Other Info: `User-controlled HTML attribute values were found. Try injecting special characters to see if XSS might be possible. The page at the following URL:

http://host.docker.internal:8090/ob/0901/oauth/authorize?client_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=cf901a77-139e-4ad6-a25d-bd1410557165&scope=saldos:leer%20movimientos:leer%20debito:tdc&login_hint=V18072448

appears to include user input in:
a(n) [input] tag [value] attribute

The user input found was:
scope=saldos:leer movimientos:leer debito:tdc

The user-controlled value was:
saldos:leer movimientos:leer debito:tdc`
* URL: http://host.docker.internal:8090/ob/0901/oauth/authorize%3Fclient_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=cf901a77-139e-4ad6-a25d-bd1410557165&scope=saldos:leer%2520movimientos:leer%2520debito:tdc&login_hint=V18072448
  * Node Name: `http://host.docker.internal:8090/ob/0901/oauth/authorize (client_id,login_hint,redirect_uri,scope,state)`
  * Method: `GET`
  * Parameter: `state`
  * Attack: ``
  * Evidence: ``
  * Other Info: `User-controlled HTML attribute values were found. Try injecting special characters to see if XSS might be possible. The page at the following URL:

http://host.docker.internal:8090/ob/0901/oauth/authorize?client_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=cf901a77-139e-4ad6-a25d-bd1410557165&scope=saldos:leer%20movimientos:leer%20debito:tdc&login_hint=V18072448

appears to include user input in:
a(n) [input] tag [value] attribute

The user input found was:
state=cf901a77-139e-4ad6-a25d-bd1410557165

The user-controlled value was:
cf901a77-139e-4ad6-a25d-bd1410557165`
* URL: http://host.docker.internal:8090/ob/0902/oauth/authorize%3Fclient_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=53e7c6ac-418c-46aa-ad87-dfbcb3352bac&scope=saldos:leer%2520movimientos:leer%2520debito:tdc&login_hint=V18072448
  * Node Name: `http://host.docker.internal:8090/ob/0902/oauth/authorize (client_id,login_hint,redirect_uri,scope,state)`
  * Method: `GET`
  * Parameter: `client_id`
  * Attack: ``
  * Evidence: ``
  * Other Info: `User-controlled HTML attribute values were found. Try injecting special characters to see if XSS might be possible. The page at the following URL:

http://host.docker.internal:8090/ob/0902/oauth/authorize?client_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=53e7c6ac-418c-46aa-ad87-dfbcb3352bac&scope=saldos:leer%20movimientos:leer%20debito:tdc&login_hint=V18072448

appears to include user input in:
a(n) [input] tag [value] attribute

The user input found was:
client_id=ahorra-mas

The user-controlled value was:
ahorra-mas`
* URL: http://host.docker.internal:8090/ob/0902/oauth/authorize%3Fclient_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=53e7c6ac-418c-46aa-ad87-dfbcb3352bac&scope=saldos:leer%2520movimientos:leer%2520debito:tdc&login_hint=V18072448
  * Node Name: `http://host.docker.internal:8090/ob/0902/oauth/authorize (client_id,login_hint,redirect_uri,scope,state)`
  * Method: `GET`
  * Parameter: `login_hint`
  * Attack: ``
  * Evidence: ``
  * Other Info: `User-controlled HTML attribute values were found. Try injecting special characters to see if XSS might be possible. The page at the following URL:

http://host.docker.internal:8090/ob/0902/oauth/authorize?client_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=53e7c6ac-418c-46aa-ad87-dfbcb3352bac&scope=saldos:leer%20movimientos:leer%20debito:tdc&login_hint=V18072448

appears to include user input in:
a(n) [input] tag [value] attribute

The user input found was:
login_hint=V18072448

The user-controlled value was:
v18072448`
* URL: http://host.docker.internal:8090/ob/0902/oauth/authorize%3Fclient_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=53e7c6ac-418c-46aa-ad87-dfbcb3352bac&scope=saldos:leer%2520movimientos:leer%2520debito:tdc&login_hint=V18072448
  * Node Name: `http://host.docker.internal:8090/ob/0902/oauth/authorize (client_id,login_hint,redirect_uri,scope,state)`
  * Method: `GET`
  * Parameter: `redirect_uri`
  * Attack: ``
  * Evidence: ``
  * Other Info: `User-controlled HTML attribute values were found. Try injecting special characters to see if XSS might be possible. The page at the following URL:

http://host.docker.internal:8090/ob/0902/oauth/authorize?client_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=53e7c6ac-418c-46aa-ad87-dfbcb3352bac&scope=saldos:leer%20movimientos:leer%20debito:tdc&login_hint=V18072448

appears to include user input in:
a(n) [input] tag [value] attribute

The user input found was:
redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback

The user-controlled value was:
http://host.docker.internal:8080/api/v1/consentimientos/callback`
* URL: http://host.docker.internal:8090/ob/0902/oauth/authorize%3Fclient_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=53e7c6ac-418c-46aa-ad87-dfbcb3352bac&scope=saldos:leer%2520movimientos:leer%2520debito:tdc&login_hint=V18072448
  * Node Name: `http://host.docker.internal:8090/ob/0902/oauth/authorize (client_id,login_hint,redirect_uri,scope,state)`
  * Method: `GET`
  * Parameter: `scope`
  * Attack: ``
  * Evidence: ``
  * Other Info: `User-controlled HTML attribute values were found. Try injecting special characters to see if XSS might be possible. The page at the following URL:

http://host.docker.internal:8090/ob/0902/oauth/authorize?client_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=53e7c6ac-418c-46aa-ad87-dfbcb3352bac&scope=saldos:leer%20movimientos:leer%20debito:tdc&login_hint=V18072448

appears to include user input in:
a(n) [input] tag [value] attribute

The user input found was:
scope=saldos:leer movimientos:leer debito:tdc

The user-controlled value was:
saldos:leer movimientos:leer debito:tdc`
* URL: http://host.docker.internal:8090/ob/0902/oauth/authorize%3Fclient_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=53e7c6ac-418c-46aa-ad87-dfbcb3352bac&scope=saldos:leer%2520movimientos:leer%2520debito:tdc&login_hint=V18072448
  * Node Name: `http://host.docker.internal:8090/ob/0902/oauth/authorize (client_id,login_hint,redirect_uri,scope,state)`
  * Method: `GET`
  * Parameter: `state`
  * Attack: ``
  * Evidence: ``
  * Other Info: `User-controlled HTML attribute values were found. Try injecting special characters to see if XSS might be possible. The page at the following URL:

http://host.docker.internal:8090/ob/0902/oauth/authorize?client_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=53e7c6ac-418c-46aa-ad87-dfbcb3352bac&scope=saldos:leer%20movimientos:leer%20debito:tdc&login_hint=V18072448

appears to include user input in:
a(n) [input] tag [value] attribute

The user input found was:
state=53e7c6ac-418c-46aa-ad87-dfbcb3352bac

The user-controlled value was:
53e7c6ac-418c-46aa-ad87-dfbcb3352bac`
* URL: http://host.docker.internal:8090/ob/C001/oauth/authorize%3Fclient_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=71e00578-1378-493a-82f0-3e2b64d49177&scope=saldos:leer%2520movimientos:leer&login_hint=V18072448
  * Node Name: `http://host.docker.internal:8090/ob/C001/oauth/authorize (client_id,login_hint,redirect_uri,scope,state)`
  * Method: `GET`
  * Parameter: `client_id`
  * Attack: ``
  * Evidence: ``
  * Other Info: `User-controlled HTML attribute values were found. Try injecting special characters to see if XSS might be possible. The page at the following URL:

http://host.docker.internal:8090/ob/C001/oauth/authorize?client_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=71e00578-1378-493a-82f0-3e2b64d49177&scope=saldos:leer%20movimientos:leer&login_hint=V18072448

appears to include user input in:
a(n) [input] tag [value] attribute

The user input found was:
client_id=ahorra-mas

The user-controlled value was:
ahorra-mas`
* URL: http://host.docker.internal:8090/ob/C001/oauth/authorize%3Fclient_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=71e00578-1378-493a-82f0-3e2b64d49177&scope=saldos:leer%2520movimientos:leer&login_hint=V18072448
  * Node Name: `http://host.docker.internal:8090/ob/C001/oauth/authorize (client_id,login_hint,redirect_uri,scope,state)`
  * Method: `GET`
  * Parameter: `login_hint`
  * Attack: ``
  * Evidence: ``
  * Other Info: `User-controlled HTML attribute values were found. Try injecting special characters to see if XSS might be possible. The page at the following URL:

http://host.docker.internal:8090/ob/C001/oauth/authorize?client_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=71e00578-1378-493a-82f0-3e2b64d49177&scope=saldos:leer%20movimientos:leer&login_hint=V18072448

appears to include user input in:
a(n) [input] tag [value] attribute

The user input found was:
login_hint=V18072448

The user-controlled value was:
v18072448`
* URL: http://host.docker.internal:8090/ob/C001/oauth/authorize%3Fclient_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=71e00578-1378-493a-82f0-3e2b64d49177&scope=saldos:leer%2520movimientos:leer&login_hint=V18072448
  * Node Name: `http://host.docker.internal:8090/ob/C001/oauth/authorize (client_id,login_hint,redirect_uri,scope,state)`
  * Method: `GET`
  * Parameter: `redirect_uri`
  * Attack: ``
  * Evidence: ``
  * Other Info: `User-controlled HTML attribute values were found. Try injecting special characters to see if XSS might be possible. The page at the following URL:

http://host.docker.internal:8090/ob/C001/oauth/authorize?client_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=71e00578-1378-493a-82f0-3e2b64d49177&scope=saldos:leer%20movimientos:leer&login_hint=V18072448

appears to include user input in:
a(n) [input] tag [value] attribute

The user input found was:
redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback

The user-controlled value was:
http://host.docker.internal:8080/api/v1/consentimientos/callback`
* URL: http://host.docker.internal:8090/ob/C001/oauth/authorize%3Fclient_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=71e00578-1378-493a-82f0-3e2b64d49177&scope=saldos:leer%2520movimientos:leer&login_hint=V18072448
  * Node Name: `http://host.docker.internal:8090/ob/C001/oauth/authorize (client_id,login_hint,redirect_uri,scope,state)`
  * Method: `GET`
  * Parameter: `scope`
  * Attack: ``
  * Evidence: ``
  * Other Info: `User-controlled HTML attribute values were found. Try injecting special characters to see if XSS might be possible. The page at the following URL:

http://host.docker.internal:8090/ob/C001/oauth/authorize?client_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=71e00578-1378-493a-82f0-3e2b64d49177&scope=saldos:leer%20movimientos:leer&login_hint=V18072448

appears to include user input in:
a(n) [input] tag [value] attribute

The user input found was:
scope=saldos:leer movimientos:leer

The user-controlled value was:
saldos:leer movimientos:leer`
* URL: http://host.docker.internal:8090/ob/C001/oauth/authorize%3Fclient_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=71e00578-1378-493a-82f0-3e2b64d49177&scope=saldos:leer%2520movimientos:leer&login_hint=V18072448
  * Node Name: `http://host.docker.internal:8090/ob/C001/oauth/authorize (client_id,login_hint,redirect_uri,scope,state)`
  * Method: `GET`
  * Parameter: `state`
  * Attack: ``
  * Evidence: ``
  * Other Info: `User-controlled HTML attribute values were found. Try injecting special characters to see if XSS might be possible. The page at the following URL:

http://host.docker.internal:8090/ob/C001/oauth/authorize?client_id=ahorra-mas&redirect_uri=http://host.docker.internal:8080/api/v1/consentimientos/callback&state=71e00578-1378-493a-82f0-3e2b64d49177&scope=saldos:leer%20movimientos:leer&login_hint=V18072448

appears to include user input in:
a(n) [input] tag [value] attribute

The user input found was:
state=71e00578-1378-493a-82f0-3e2b64d49177

The user-controlled value was:
71e00578-1378-493a-82f0-3e2b64d49177`


Instances: 15

### Solution

Validate all input and sanitize output it before writing to any HTML attributes.

### Reference


* [ https://cheatsheetseries.owasp.org/cheatsheets/Input_Validation_Cheat_Sheet.html ](https://cheatsheetseries.owasp.org/cheatsheets/Input_Validation_Cheat_Sheet.html)


#### CWE Id: [ 20 ](https://cwe.mitre.org/data/definitions/20.html)


#### WASC Id: 20

#### Source ID: 3


