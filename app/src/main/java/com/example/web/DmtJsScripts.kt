package com.example.web

import org.json.JSONObject

object DmtJsScripts {

    const val EXTRACT_GOOGLE_USER_JS = """
        (function() {
            try {
                var email = '';
                var name = '';
                var emailRegex = /[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}/g;
                var candidates = document.querySelectorAll('[data-email], [aria-label*="@"], .gb_d, .gb_e, .yAlK0b, #profileIdentifier');
                for (var i = 0; i < candidates.length; i++) {
                    var el = candidates[i];
                    var attrEmail = el.getAttribute('data-email');
                    if (attrEmail && attrEmail.indexOf('@') !== -1) {
                        email = attrEmail.trim();
                        break;
                    }
                    var label = (el.getAttribute('aria-label') || '') + ' ' + (el.innerText || '');
                    var match = label.match(emailRegex);
                    if (match && match.length > 0) {
                        email = match[0].trim();
                        break;
                    }
                }
                if (!email) {
                    var bodyMatch = (document.body ? document.body.innerText : '').match(emailRegex);
                    if (bodyMatch && bodyMatch.length > 0) {
                        email = bodyMatch[0].trim();
                    }
                }
                var heading = document.querySelector('h1, .XY0ASe');
                if (heading && heading.innerText) {
                    var txt = heading.innerText.trim();
                    if (txt.length > 0 && txt.length < 60 && txt.indexOf('Google') === -1) {
                        name = txt.replace(/^Welcome,\s*/i, '');
                    }
                }
                return JSON.stringify({ email: email, name: name });
            } catch (e) {
                return JSON.stringify({ email: '', name: '' });
            }
        })();
    """

    const val INSPECT_DMT_PAGE_JS = """
        (function() {
            try {
                var url = window.location.href || '';
                var lowerUrl = url.toLowerCase();
                var bodyText = document.body ? (document.body.innerText || '') : '';
                var lowerBody = bodyText.toLowerCase();

                // 1. Check if redirected to Google / LankaGate / Portal login
                if (lowerUrl.indexOf('accounts.google.com') !== -1 ||
                    lowerUrl.indexOf('lankagate') !== -1 ||
                    (lowerUrl.indexOf('login') !== -1 && lowerUrl.indexOf('showlimitedinformationentry') === -1) ||
                    (lowerBody.indexOf('sign in with google') !== -1 && !document.querySelector('input[type="text"]'))) {
                    return JSON.stringify({ status: 'login_required', url: url });
                }

                // 2. Collect error/alert messages if any
                var errors = [];
                var errSelectors = '.errorMessage, .actionMessage, .alert-danger, .error, .errormsg, ul.errorMessage li, span.error, font[color="red"]';
                document.querySelectorAll(errSelectors).forEach(function(el) {
                    var t = (el.innerText || '').trim();
                    if (t && t.length > 2 && errors.indexOf(t) === -1) errors.push(t);
                });

                // 3. Extract structured key-value pairs from tables or labeled rows
                var fields = {};
                var addField = function(k, v) {
                    var key = (k || '').replace(/[:\u00A0]+$/g, '').replace(/\s+/g, ' ').trim();
                    var val = (v || '').replace(/\s+/g, ' ').trim();
                    if (key && val && key.length <= 80 && val.length <= 400) {
                        if (key.toLowerCase().indexOf('enter') === -1 && key.toLowerCase().indexOf('captcha') === -1) {
                            fields[key] = val;
                        }
                    }
                };

                document.querySelectorAll('table tr').forEach(function(row) {
                    var cells = row.querySelectorAll('th, td');
                    if (cells.length >= 2) {
                        var hasInput = row.querySelector('input[type="text"], select, textarea');
                        if (!hasInput) {
                            var k = cells[0].innerText || '';
                            var v = cells[1].innerText || '';
                            if (cells.length === 3 && (!v.trim() || v.trim() === ':')) {
                                v = cells[2].innerText || '';
                            }
                            addField(k, v);
                        }
                    }
                });

                // Also check Bootstrap / div-based rows if table extraction found few fields
                if (Object.keys(fields).length < 3) {
                    document.querySelectorAll('.form-group, .row, dl').forEach(function(block) {
                        var hasInput = block.querySelector('input[type="text"], select, textarea');
                        if (hasInput) return;
                        var label = block.querySelector('label, dt, .control-label, strong, b');
                        var valueEl = block.querySelector('dd, span, p, div:last-child');
                        if (label && valueEl && label !== valueEl) {
                            addField(label.innerText, valueEl.innerText);
                        }
                    });
                }

                // Check if extracted fields represent actual vehicle details
                var joinedKeys = Object.keys(fields).join(' ').toLowerCase();
                var hasVehicleResult = (
                    joinedKeys.indexOf('engine') !== -1 ||
                    joinedKeys.indexOf('chassis') !== -1 ||
                    joinedKeys.indexOf('make') !== -1 ||
                    joinedKeys.indexOf('vehicle class') !== -1 ||
                    joinedKeys.indexOf('year of manufacture') !== -1 ||
                    joinedKeys.indexOf('absolute') !== -1
                );

                if (hasVehicleResult && Object.keys(fields).length >= 3) {
                    return JSON.stringify({
                        status: 'results',
                        url: url,
                        fields: fields,
                        errorMessage: errors.join('\n')
                    });
                }

                // 4. Inspect form state (inputs, captcha image, recaptcha, province select)
                var hasRecaptcha = !!(
                    document.querySelector('.g-recaptcha, iframe[src*="recaptcha"], [data-sitekey]')
                );

                var captchaBase64 = '';
                var hasImageCaptcha = false;
                var imgs = document.querySelectorAll('img');
                for (var i = 0; i < imgs.length; i++) {
                    var img = imgs[i];
                    var src = (img.getAttribute('src') || '').toLowerCase();
                    var id = (img.id || '').toLowerCase();
                    var alt = (img.alt || '').toLowerCase();
                    if (src.indexOf('captcha') !== -1 || id.indexOf('captcha') !== -1 || alt.indexOf('captcha') !== -1 || src.indexOf('jcaptcha') !== -1 || src.indexOf('simplecaptcha') !== -1) {
                        hasImageCaptcha = true;
                        try {
                            if (img.complete && img.naturalWidth > 0) {
                                var canvas = document.createElement('canvas');
                                canvas.width = img.naturalWidth;
                                canvas.height = img.naturalHeight;
                                var ctx = canvas.getContext('2d');
                                ctx.drawImage(img, 0, 0);
                                captchaBase64 = canvas.toDataURL('image/png');
                            }
                        } catch (imgErr) {}
                        break;
                    }
                }

                // Detect province dropdown if present
                var provinces = [];
                var selects = document.querySelectorAll('select');
                for (var s = 0; s < selects.length; s++) {
                    var sel = selects[s];
                    var selHint = ((sel.name || '') + ' ' + (sel.id || '')).toLowerCase();
                    if (selHint.indexOf('prov') !== -1 || sel.options.length >= 8) {
                        for (var o = 0; o < sel.options.length; o++) {
                            var optText = (sel.options[o].text || '').trim();
                            if (optText) provinces.push(optText);
                        }
                        break;
                    }
                }

                var hasFormInputs = document.querySelectorAll('input[type="text"], input:not([type])').length >= 1;

                return JSON.stringify({
                    status: hasFormInputs ? 'form_ready' : 'unknown',
                    url: url,
                    hasImageCaptcha: hasImageCaptcha,
                    captchaBase64: captchaBase64,
                    hasRecaptcha: hasRecaptcha,
                    provinces: provinces,
                    errorMessage: errors.join('\n')
                });
            } catch (e) {
                return JSON.stringify({ status: 'error', errorMessage: String(e) });
            }
        })();
    """

    fun buildFillAndSubmitJs(
        registrationNumber: String,
        chassisNumber: String,
        captchaCode: String,
        province: String = ""
    ): String {
        val regEscaped = JSONObject.quote(registrationNumber.trim())
        val chassisEscaped = JSONObject.quote(chassisNumber.trim())
        val captchaEscaped = JSONObject.quote(captchaCode.trim())
        val provEscaped = JSONObject.quote(province.trim())

        return """
            (function() {
                try {
                    var regVal = $regEscaped;
                    var chassisVal = $chassisEscaped;
                    var captchaVal = $captchaEscaped;
                    var provVal = $provEscaped;

                    var setNativeVal = function(el, val) {
                        if (!el) return;
                        el.focus();
                        el.value = val;
                        el.dispatchEvent(new Event('input', { bubbles: true }));
                        el.dispatchEvent(new Event('change', { bubbles: true }));
                    };

                    if (provVal) {
                        var selects = document.querySelectorAll('select');
                        for (var s = 0; s < selects.length; s++) {
                            var sel = selects[s];
                            for (var o = 0; o < sel.options.length; o++) {
                                if ((sel.options[o].text || '').trim().toLowerCase() === provVal.toLowerCase() ||
                                    (sel.options[o].value || '').trim().toLowerCase() === provVal.toLowerCase()) {
                                    sel.selectedIndex = o;
                                    sel.dispatchEvent(new Event('change', { bubbles: true }));
                                    break;
                                }
                            }
                        }
                    }

                    var inputs = Array.prototype.slice.call(
                        document.querySelectorAll('input[type="text"], input:not([type])')
                    ).filter(function(el) {
                        return el.offsetParent !== null && !el.disabled && !el.readOnly;
                    });

                    var regInput = null;
                    var chassisInput = null;
                    var captchaInput = null;

                    inputs.forEach(function(el) {
                        var hint = ((el.name || '') + ' ' + (el.id || '') + ' ' + (el.placeholder || '')).toLowerCase();
                        if (!regInput && (hint.indexOf('reg') !== -1 || hint.indexOf('veh') !== -1 || hint.indexOf('plate') !== -1 || hint.indexOf('vno') !== -1)) {
                            regInput = el;
                        } else if (!chassisInput && (hint.indexOf('chas') !== -1 || hint.indexOf('vin') !== -1)) {
                            chassisInput = el;
                        } else if (!captchaInput && (hint.indexOf('cap') !== -1 || hint.indexOf('code') !== -1 || hint.indexOf('sec') !== -1)) {
                            captchaInput = el;
                        }
                    });

                    // Positional fallback if field names differ
                    if (!regInput && inputs.length >= 1) regInput = inputs[0];
                    if (!chassisInput && inputs.length >= 2) {
                        chassisInput = inputs.find(function(i) { return i !== regInput && i !== captchaInput; }) || inputs[1];
                    }
                    if (!captchaInput && inputs.length >= 3) {
                        captchaInput = inputs.find(function(i) { return i !== regInput && i !== chassisInput; });
                    }

                    if (!regInput && !chassisInput) {
                        return JSON.stringify({ submitted: false, reason: 'Form fields not found on portal page' });
                    }

                    if (regInput) setNativeVal(regInput, regVal);
                    if (chassisInput) setNativeVal(chassisInput, chassisVal);
                    if (captchaInput && captchaVal) setNativeVal(captchaInput, captchaVal);

                    var submitBtn = document.querySelector('input[type="submit"], button[type="submit"], button[id*="submit"], input[value*="Search"], input[value*="Submit"], input[value*="View"], button');
                    if (submitBtn) {
                        submitBtn.click();
                        return JSON.stringify({ submitted: true });
                    }
                    var form = (regInput && regInput.form) || document.querySelector('form');
                    if (form) {
                        form.submit();
                        return JSON.stringify({ submitted: true });
                    }
                    return JSON.stringify({ submitted: false, reason: 'Submit button not found' });
                } catch (e) {
                    return JSON.stringify({ submitted: false, reason: String(e) });
                }
            })();
        """
    }

    const val REFRESH_CAPTCHA_JS = """
        (function() {
            var refreshEl = document.querySelector('a[onclick*="captcha"], img[onclick*="captcha"], button[onclick*="captcha"], a[id*="refresh"], img[id*="refresh"]');
            if (refreshEl) {
                refreshEl.click();
                return true;
            }
            var img = document.querySelector('img[src*="captcha"], img[id*="captcha"], img[src*="jcaptcha"]');
            if (img && img.src) {
                var base = img.src.split('?')[0];
                img.src = base + '?t=' + new Date().getTime();
                return true;
            }
            return false;
        })();
    """
}
