#ifndef NETNEST_WEB_SETUP_PAGE_H
#define NETNEST_WEB_SETUP_PAGE_H

#include <Arduino.h>

// Self-contained, responsive HTML5 Setup Portal stored in Flash ROM (0 bytes dynamic RAM)
static const char SETUP_HTML[] PROGMEM = R"rawliteral(
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>NetNest Lite Setup</title>
  <style>
    * { box-sizing: border-box; margin: 0; padding: 0; font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif; }
    body { background-color: #0b1120; color: #f8fafc; display: flex; justify-content: center; align-items: center; min-height: 100vh; padding: 16px; }
    .card { background-color: #1e293b; border: 1px solid #334155; border-radius: 16px; max-width: 440px; width: 100%; padding: 28px 24px; box-shadow: 0 10px 25px -5px rgba(0, 0, 0, 0.5); }
    .header { text-align: center; margin-bottom: 24px; }
    .logo { width: 56px; height: 56px; background: linear-gradient(135deg, #10b981, #059669); border-radius: 14px; display: inline-flex; align-items: center; justify-content: center; margin-bottom: 12px; box-shadow: 0 4px 12px rgba(16, 185, 129, 0.35); }
    .logo svg { width: 32px; height: 32px; fill: white; }
    h1 { font-size: 22px; font-weight: 700; color: #ffffff; margin-bottom: 4px; }
    p.sub { font-size: 13px; color: #94a3b8; }
    .section-title { font-size: 14px; font-weight: 600; text-transform: uppercase; letter-spacing: 0.5px; color: #10b981; margin: 20px 0 10px 0; }
    .form-group { margin-bottom: 16px; text-align: left; }
    label { display: block; font-size: 13px; font-weight: 500; color: #cbd5e1; margin-bottom: 6px; }
    select, input[type="text"], input[type="password"] { width: 100%; padding: 12px 14px; background-color: #0f172a; border: 1px solid #475569; border-radius: 10px; color: #ffffff; font-size: 14px; outline: none; transition: border-color 0.2s; }
    select:focus, input:focus { border-color: #10b981; }
    .input-row { display: flex; gap: 8px; }
    .btn-secondary { background-color: #334155; border: none; color: #cbd5e1; padding: 0 14px; border-radius: 10px; cursor: pointer; font-size: 13px; font-weight: 500; transition: background-color 0.2s; white-space: nowrap; }
    .btn-secondary:hover { background-color: #475569; }
    .toggle-pass { font-size: 12px; color: #94a3b8; cursor: pointer; margin-top: 4px; display: inline-block; }
    .toggle-pass:hover { color: #cbd5e1; }
    .btn-primary { width: 100%; padding: 14px; background: linear-gradient(135deg, #10b981, #059669); border: none; border-radius: 10px; color: white; font-size: 15px; font-weight: 600; cursor: pointer; margin-top: 12px; box-shadow: 0 4px 14px rgba(16, 185, 129, 0.4); transition: transform 0.1s, opacity 0.2s; }
    .btn-primary:active { transform: scale(0.98); }
    .btn-primary:disabled { opacity: 0.6; cursor: not-allowed; }
    .status-msg { font-size: 13px; margin-top: 12px; text-align: center; color: #f87171; display: none; }
    .status-msg.info { color: #38bdf8; display: block; }
    .status-msg.success { color: #34d399; display: block; }
    .modal { position: fixed; top: 0; left: 0; width: 100%; height: 100%; background: rgba(11, 17, 32, 0.9); display: none; justify-content: center; align-items: center; z-index: 100; padding: 20px; }
    .modal-box { background: #1e293b; border: 1px solid #334155; border-radius: 16px; padding: 28px; max-width: 380px; text-align: center; }
    .spinner { border: 3px solid rgba(255,255,255,0.1); border-left-color: #10b981; border-radius: 50%; width: 36px; height: 36px; animation: spin 1s linear infinite; margin: 0 auto 16px auto; }
    @keyframes spin { 0% { transform: rotate(0deg); } 100% { transform: rotate(360deg); } }
  </style>
</head>
<body>
  <div class="card">
    <div class="header">
      <div class="logo">
        <svg viewBox="0 0 24 24"><path d="M12 2L4 5v6.09c0 5.05 3.41 9.76 8 10.91 4.59-1.15 8-5.86 8-10.91V5l-8-3zm1 14h-2v-2h2v2zm0-4h-2V7h2v5z"/></svg>
      </div>
      <h1>NetNest Lite</h1>
      <p class="sub">First-Time Appliance Setup</p>
    </div>

    <div class="section-title">Home Wi-Fi Network</div>
    <div class="form-group">
      <label for="wifiSelect">Select Network</label>
      <div class="input-row">
        <select id="wifiSelect" onchange="onSsidChange()">
          <option value="">Scanning nearby networks...</option>
        </select>
        <button type="button" class="btn-secondary" onclick="scanWifi()">Refresh</button>
      </div>
    </div>

    <div class="form-group" id="manualSsidGroup" style="display: none;">
      <label for="manualSsid">Network Name (SSID)</label>
      <input type="text" id="manualSsid" placeholder="Enter Wi-Fi SSID">
    </div>

    <div class="form-group">
      <label for="wifiPass">Wi-Fi Password</label>
      <input type="password" id="wifiPass" placeholder="Enter Wi-Fi Password">
      <span class="toggle-pass" onclick="togglePass('wifiPass')">Show password</span>
    </div>

    <div id="passcodeSection">
      <div class="section-title">Admin Passcode</div>
      <div class="form-group">
        <label for="adminPass">Create 4-6 Digit Passcode</label>
        <input type="password" id="adminPass" maxlength="6" placeholder="e.g. 123456" pattern="[0-9]*" inputmode="numeric">
        <span class="toggle-pass" onclick="togglePass('adminPass')">Show passcode</span>
      </div>
    </div>

    <button type="button" id="submitBtn" class="btn-primary" onclick="submitSetup()">Save & Connect</button>
    <div id="statusMsg" class="status-msg"></div>
  </div>

  <div id="loadingModal" class="modal">
    <div class="modal-box">
      <div class="spinner"></div>
      <h3 style="font-size: 17px; margin-bottom: 8px;">Connecting NetNest Lite</h3>
      <p id="modalDesc" style="font-size: 13px; color: #94a3b8; line-height: 1.5;">Saving network credentials and connecting to your home Wi-Fi... Please wait.</p>
    </div>
  </div>

  <script>
    let isInitialized = false;

    window.onload = function() {
      checkAuthStatus();
      scanWifi();
    };

    function togglePass(id) {
      const el = document.getElementById(id);
      el.type = el.type === "password" ? "text" : "password";
    }

    function checkAuthStatus() {
      fetch('/api/v1/auth/status')
        .then(r => r.json())
        .then(d => {
          if (d.is_initialized) {
            isInitialized = true;
            document.getElementById('passcodeSection').style.display = 'none';
          }
        })
        .catch(() => {});
    }

    function scanWifi() {
      const select = document.getElementById('wifiSelect');
      select.innerHTML = '<option value="">Scanning nearby networks...</option>';
      fetch('/api/v1/system/wifi/scan')
        .then(r => {
          if (r.status === 202) {
            setTimeout(scanWifi, 1500);
            return null;
          }
          return r.json();
        })
        .then(data => {
          if (!data) return;
          select.innerHTML = '';
          if (data.length === 0) {
            select.innerHTML = '<option value="__manual__">No networks found (Enter manually)</option>';
            onSsidChange();
            return;
          }
          const defaultOpt = document.createElement('option');
          defaultOpt.value = '';
          defaultOpt.text = '-- Select your home Wi-Fi --';
          select.appendChild(defaultOpt);

          data.forEach(net => {
            const opt = document.createElement('option');
            opt.value = net.ssid;
            const signal = net.rssi > -60 ? '📶 Strong' : (net.rssi > -75 ? '📶 Medium' : '📶 Weak');
            opt.text = net.ssid + ' (' + signal + (net.secure ? ' 🔒' : '') + ')';
            select.appendChild(opt);
          });

          const manualOpt = document.createElement('option');
          manualOpt.value = '__manual__';
          manualOpt.text = '➕ Enter hidden / other network...';
          select.appendChild(manualOpt);
        })
        .catch(() => {
          select.innerHTML = '<option value="__manual__">Manual configuration</option>';
          onSsidChange();
        });
    }

    function onSsidChange() {
      const select = document.getElementById('wifiSelect');
      const manualGroup = document.getElementById('manualSsidGroup');
      if (select.value === '__manual__') {
        manualGroup.style.display = 'block';
      } else {
        manualGroup.style.display = 'none';
      }
    }

    function submitSetup() {
      const select = document.getElementById('wifiSelect');
      let ssid = select.value === '__manual__' ? document.getElementById('manualSsid').value.trim() : select.value;
      const wifiPass = document.getElementById('wifiPass').value;
      const adminPass = document.getElementById('adminPass').value.trim();
      const statusMsg = document.getElementById('statusMsg');

      if (!ssid) {
        statusMsg.className = 'status-msg';
        statusMsg.innerText = 'Please select or enter your Wi-Fi network name.';
        statusMsg.style.display = 'block';
        return;
      }

      if (!isInitialized && adminPass && adminPass.length < 4) {
        statusMsg.className = 'status-msg';
        statusMsg.innerText = 'Passcode must be between 4 and 6 digits.';
        statusMsg.style.display = 'block';
        return;
      }

      statusMsg.style.display = 'none';
      document.getElementById('loadingModal').style.display = 'flex';
      document.getElementById('submitBtn').disabled = true;

      // 1. If passcode is provided and box not initialized, set it up first
      const setupPromise = (!isInitialized && adminPass.length >= 4)
        ? fetch('/api/v1/auth/setup', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ passcode: adminPass })
          })
        : Promise.resolve();

      setupPromise.then(() => {
        // 2. Submit Wi-Fi credentials
        return fetch('/api/v1/system/wifi', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ ssid: ssid, password: wifiPass })
        });
      })
      .then(r => r.json())
      .then(d => {
        document.getElementById('modalDesc').innerHTML = 
          '<strong>Connected!</strong> NetNest Lite is rebooting to join <em>' + ssid + '</em>.<br><br>' +
          '1. Reconnect your phone to <strong>' + ssid + '</strong>.<br>' +
          '2. Open the <strong>NetNest Mobile App</strong> to manage your devices.';
      })
      .catch(err => {
        document.getElementById('modalDesc').innerHTML = 
          'Network command sent. NetNest Lite is now joining <em>' + ssid + '</em>.<br><br>' +
          'Please reconnect your phone to your home Wi-Fi and open the NetNest App.';
      });
    }
  </script>
</body>
</html>
)rawliteral";

#endif // NETNEST_WEB_SETUP_PAGE_H
