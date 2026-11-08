# Task List: Dual-IP DNS Appliance Architecture (Tenda Router Fix)

- [x] Test live binding of secondary IP `192.168.0.172` on Debian appliance `enp0s3:1`
- [x] Verify DNS resolution on secondary IP: `nslookup google.com 192.168.0.172` succeeds
- [x] Task 1.1: Add `sync_secondary_virtual_ip()` to `backend/app/services/policy_reconciliation_service.py`
- [x] Task 1.2: Add unit tests in `backend/tests/services/test_policy_reconciliation_service.py` (19/19 passed)
- [x] Task 1.3: Configure persistent secondary IP in `/etc/network/interfaces.d/netnest-secondary.cfg` and deploy to appliance
- [x] Task 2.1: Update `RouterAssistantBottomSheet.kt` with Primary (`.171`) and Secondary (`.172`) 1-tap copy cards
- [x] Task 2.2: Update `DnsDiagnosticRepositoryImpl.kt` to recognize dual NetNest IPs as `SHIELDED`
- [x] Task 2.3: Run Android unit tests and compile `:app:assembleDebug`
- [x] Task 2.4: Install updated APK to Google Pixel 9
- [x] Task 3.1: Guide user to enter `192.168.0.171` and `192.168.0.172` into Tenda router portal
- [x] Task 3.2: Verify zero-leak blocking on physical device (Verified by user: "great, it working perfectly!")
