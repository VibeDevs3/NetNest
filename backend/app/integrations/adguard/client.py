import httpx
from pydantic import ValidationError
from .schemas import AdGuardStatus, QueryLogPage, AdGuardClientsResponse, AdGuardStatsResponse, AdGuardDhcpStatus

class AdGuardError(Exception):
    pass

class AdGuardUnavailableError(AdGuardError):
    pass

class AdGuardAuthError(AdGuardError):
    pass

class AdGuardResponseError(AdGuardError):
    pass

class AdGuardClient:
    def __init__(self, base_url: str, username: str, password: str | None, timeout_seconds: int = 5):
        self.base_url = base_url.rstrip("/")
        pwd = password.get_secret_value() if hasattr(password, "get_secret_value") else password
        self.auth = (username, pwd) if username and pwd else None
        self.timeout = timeout_seconds

    def _get_client(self) -> httpx.Client:
        return httpx.Client(auth=self.auth, timeout=self.timeout, follow_redirects=False)

    def get_status(self) -> AdGuardStatus:
        if not self.auth:
            raise AdGuardAuthError("AdGuard credentials not configured")
        
        try:
            with self._get_client() as client:
                resp = client.get(f"{self.base_url}/control/status")
        except httpx.RequestError as e:
            raise AdGuardUnavailableError("Failed to connect to AdGuard") from e

        if resp.status_code == 401 or resp.status_code == 403:
            raise AdGuardAuthError("AdGuard authentication failed")
        if resp.status_code != 200:
            raise AdGuardResponseError(f"AdGuard returned status {resp.status_code}")

        try:
            return AdGuardStatus.model_validate(resp.json())
        except (ValueError, ValidationError) as e:
            raise AdGuardResponseError("Invalid status response from AdGuard") from e

    def get_querylog(self, limit: int = 500, older_than: str | None = None) -> QueryLogPage:
        if not self.auth:
            raise AdGuardAuthError("AdGuard credentials not configured")

        params = {"limit": limit}
        if older_than:
            params["older_than"] = older_than

        try:
            with self._get_client() as client:
                resp = client.get(f"{self.base_url}/control/querylog", params=params)
        except httpx.RequestError as e:
            raise AdGuardUnavailableError("Failed to connect to AdGuard") from e

        if resp.status_code == 401 or resp.status_code == 403:
            raise AdGuardAuthError("AdGuard authentication failed")
        if resp.status_code != 200:
            raise AdGuardResponseError(f"AdGuard returned status {resp.status_code}")

        try:
            return QueryLogPage.model_validate(resp.json())
        except (ValueError, ValidationError) as e:
            raise AdGuardResponseError("Invalid querylog response from AdGuard") from e

    def set_rules(self, rules: list[str]) -> bool:
        if not self.auth:
            raise AdGuardAuthError("AdGuard credentials not configured")

        try:
            with self._get_client() as client:
                resp = client.post(
                    f"{self.base_url}/control/filtering/set_rules",
                    json={"rules": rules}
                )
        except httpx.RequestError as e:
            raise AdGuardUnavailableError("Failed to connect to AdGuard") from e

        if resp.status_code == 401 or resp.status_code == 403:
            raise AdGuardAuthError("AdGuard authentication failed")
        if resp.status_code != 200:
            raise AdGuardResponseError(f"AdGuard returned status {resp.status_code}")

        return True

    def get_clients(self) -> AdGuardClientsResponse:
        if not self.auth:
            raise AdGuardAuthError("AdGuard credentials not configured")

        try:
            with self._get_client() as client:
                resp = client.get(f"{self.base_url}/control/clients")
        except httpx.RequestError as e:
            raise AdGuardUnavailableError("Failed to connect to AdGuard") from e

        if resp.status_code == 401 or resp.status_code == 403:
            raise AdGuardAuthError("AdGuard authentication failed")
        if resp.status_code != 200:
            raise AdGuardResponseError(f"AdGuard returned status {resp.status_code}")

        try:
            return AdGuardClientsResponse.model_validate(resp.json())
        except (ValueError, ValidationError) as e:
            raise AdGuardResponseError("Invalid clients response from AdGuard") from e

    def add_client(self, client_data: dict) -> bool:
        if not self.auth:
            raise AdGuardAuthError("AdGuard credentials not configured")

        try:
            with self._get_client() as client:
                resp = client.post(
                    f"{self.base_url}/control/clients/add",
                    json=client_data
                )
        except httpx.RequestError as e:
            raise AdGuardUnavailableError("Failed to connect to AdGuard") from e

        if resp.status_code in (401, 403):
            raise AdGuardAuthError("AdGuard authentication failed")
        if resp.status_code != 200:
            raise AdGuardResponseError(f"AdGuard add_client returned status {resp.status_code}: {resp.text}")

        return True

    def update_client(self, name: str, client_data: dict) -> bool:
        if not self.auth:
            raise AdGuardAuthError("AdGuard credentials not configured")

        try:
            with self._get_client() as client:
                resp = client.post(
                    f"{self.base_url}/control/clients/update",
                    json={"name": name, "data": client_data}
                )
        except httpx.RequestError as e:
            raise AdGuardUnavailableError("Failed to connect to AdGuard") from e

        if resp.status_code in (401, 403):
            raise AdGuardAuthError("AdGuard authentication failed")
        if resp.status_code != 200:
            raise AdGuardResponseError(f"AdGuard update_client returned status {resp.status_code}: {resp.text}")

        return True

    def delete_client(self, name: str) -> bool:
        if not self.auth:
            raise AdGuardAuthError("AdGuard credentials not configured")

        try:
            with self._get_client() as client:
                resp = client.post(
                    f"{self.base_url}/control/clients/delete",
                    json={"name": name}
                )
        except httpx.RequestError as e:
            raise AdGuardUnavailableError("Failed to connect to AdGuard") from e

        if resp.status_code in (401, 403):
            raise AdGuardAuthError("AdGuard authentication failed")
        if resp.status_code != 200:
            raise AdGuardResponseError(f"AdGuard delete_client returned status {resp.status_code}: {resp.text}")

        return True

    def sync_client(self, client_data: dict) -> bool:
        """
        Idempotently adds or updates a persistent client in AdGuard Home.
        Matches by client name or any overlapping identifier (IP / MAC).
        """
        if not self.auth:
            raise AdGuardAuthError("AdGuard credentials not configured")

        name = client_data.get("name", "")
        ids = set(client_data.get("ids", []))
        existing_clients = self.get_clients().clients

        matched_existing_name: str | None = None
        for c in existing_clients:
            if c.name == name or any(cid in ids for cid in c.ids):
                matched_existing_name = c.name
                break

        if matched_existing_name:
            return self.update_client(matched_existing_name, client_data)
        else:
            return self.add_client(client_data)

    def set_protection(self, enabled: bool) -> bool:
        if not self.auth:
            raise AdGuardAuthError("AdGuard credentials not configured")

        try:
            with self._get_client() as client:
                resp = client.post(
                    f"{self.base_url}/control/protection",
                    json={"enabled": enabled}
                )
        except httpx.RequestError as e:
            raise AdGuardUnavailableError("Failed to connect to AdGuard") from e

        if resp.status_code == 401 or resp.status_code == 403:
            raise AdGuardAuthError("AdGuard authentication failed")
        if resp.status_code != 200:
            raise AdGuardResponseError(f"AdGuard returned status {resp.status_code}")

        return True

    def get_stats(self, time_units: str = "hours") -> AdGuardStatsResponse:
        if not self.auth:
            raise AdGuardAuthError("AdGuard credentials not configured")

        params = {}
        if time_units:
            params["time_units"] = time_units

        try:
            with self._get_client() as client:
                resp = client.get(f"{self.base_url}/control/stats", params=params)
        except httpx.RequestError as e:
            raise AdGuardUnavailableError("Failed to connect to AdGuard") from e

        if resp.status_code == 401 or resp.status_code == 403:
            raise AdGuardAuthError("AdGuard authentication failed")
        if resp.status_code != 200:
            raise AdGuardResponseError(f"AdGuard returned status {resp.status_code}")

        try:
            return AdGuardStatsResponse.model_validate(resp.json())
        except (ValueError, ValidationError) as e:
            raise AdGuardResponseError("Invalid stats response from AdGuard") from e

    def get_dhcp_status(self) -> AdGuardDhcpStatus:
        if not self.auth:
            raise AdGuardAuthError("AdGuard credentials not configured")

        try:
            with self._get_client() as client:
                resp = client.get(f"{self.base_url}/control/dhcp/status")
        except httpx.RequestError as e:
            raise AdGuardUnavailableError("Failed to connect to AdGuard") from e

        if resp.status_code == 401 or resp.status_code == 403:
            raise AdGuardAuthError("AdGuard authentication failed")
        if resp.status_code != 200:
            raise AdGuardResponseError(f"AdGuard returned status {resp.status_code}")

        try:
            return AdGuardDhcpStatus.model_validate(resp.json())
        except (ValueError, ValidationError) as e:
            raise AdGuardResponseError("Invalid DHCP status response from AdGuard") from e

    def set_dhcp_config(self, config: dict) -> bool:
        if not self.auth:
            raise AdGuardAuthError("AdGuard credentials not configured")

        try:
            with self._get_client() as client:
                resp = client.post(f"{self.base_url}/control/dhcp/set_config", json=config)
        except httpx.RequestError as e:
            raise AdGuardUnavailableError("Failed to connect to AdGuard") from e

        if resp.status_code == 401 or resp.status_code == 403:
            raise AdGuardAuthError("AdGuard authentication failed")
        if resp.status_code != 200:
            raise AdGuardResponseError(f"AdGuard returned status {resp.status_code}")

        return True

    def clear_querylog(self) -> bool:
        if not self.auth:
            raise AdGuardAuthError("AdGuard credentials not configured")

        try:
            with self._get_client() as client:
                resp = client.post(f"{self.base_url}/control/querylog_clear")
        except httpx.RequestError as e:
            raise AdGuardUnavailableError("Failed to connect to AdGuard") from e

        if resp.status_code in (401, 403):
            raise AdGuardAuthError("AdGuard authentication failed")
        if resp.status_code != 200:
            raise AdGuardResponseError(f"AdGuard querylog_clear returned status {resp.status_code}")

        return True

    def reset_stats(self) -> bool:
        if not self.auth:
            raise AdGuardAuthError("AdGuard credentials not configured")

        try:
            with self._get_client() as client:
                resp = client.post(f"{self.base_url}/control/stats_reset")
        except httpx.RequestError as e:
            raise AdGuardUnavailableError("Failed to connect to AdGuard") from e

        if resp.status_code in (401, 403):
            raise AdGuardAuthError("AdGuard authentication failed")
        if resp.status_code != 200:
            raise AdGuardResponseError(f"AdGuard stats_reset returned status {resp.status_code}")

        return True

