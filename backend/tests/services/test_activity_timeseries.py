from datetime import datetime, timedelta, timezone

import pytest

from app.models.activity import ActivityEvent, HourlyActivityAggregate
from app.services.activity_service import get_timeseries


NOW_UTC = datetime(2026, 10, 27, 10, 0, tzinfo=timezone.utc)  # 16:00 Asia/Dhaka
DHK = timezone(timedelta(hours=6))


def _seed(db, event_time_utc: datetime, action: str, fingerprint: str):
    db.add(
        ActivityEvent(
            timestamp=event_time_utc,
            domain="example.com",
            action=action,
            source_fingerprint=fingerprint,
        )
    )
    db.commit()


@pytest.fixture(autouse=True)
def _clean(db):
    db.query(ActivityEvent).delete()
    db.query(HourlyActivityAggregate).delete()
    db.commit()
    yield
    db.query(ActivityEvent).delete()
    db.query(HourlyActivityAggregate).delete()
    db.commit()


def test_today_hour_returns_full_local_day_with_zero_fill(db):
    series = get_timeseries(db, range_key="today", bucket="hour", tz_name="Asia/Dhaka", now=NOW_UTC)

    assert series.range == "today"
    assert series.bucket == "hour"
    assert len(series.buckets) == 24
    # Local midnight in Dhaka is 18:00 UTC the previous day.
    assert series.buckets[0].start == datetime(2026, 10, 27, 0, 0, tzinfo=DHK)
    assert series.buckets[-1].start == datetime(2026, 10, 27, 23, 0, tzinfo=DHK)
    assert all(bucket.total == 0 for bucket in series.buckets)


def test_events_land_in_the_local_bucket(db):
    # 08:30 UTC == 14:30 local
    _seed(db, datetime(2026, 10, 27, 8, 30, tzinfo=timezone.utc), "BLOCK", "ts-1")
    _seed(db, datetime(2026, 10, 27, 8, 45, tzinfo=timezone.utc), "ALLOW", "ts-2")

    series = get_timeseries(db, range_key="today", bucket="hour", tz_name="Asia/Dhaka", now=NOW_UTC)

    bucket = series.buckets[14]
    assert bucket.start.hour == 14
    assert bucket.total == 2
    assert bucket.blocked == 1
    assert bucket.allowed == 1
    assert series.totals.total == 2
    assert series.totals == type(series.totals)(total=2, blocked=1, allowed=1)


def test_previous_local_day_is_excluded_from_today(db):
    # 17:30 UTC on the 26th is 23:30 local on the 26th -> previous day.
    _seed(db, datetime(2026, 10, 26, 17, 30, tzinfo=timezone.utc), "ALLOW", "ts-old")

    series = get_timeseries(db, range_key="today", bucket="hour", tz_name="Asia/Dhaka", now=NOW_UTC)

    assert series.totals.total == 0
    assert sum(bucket.total for bucket in series.buckets) == 0


def test_seven_days_day_bucket(db):
    _seed(db, datetime(2026, 10, 21, 4, 0, tzinfo=timezone.utc), "BLOCK", "ts-7d-1")  # 10:00 local on 21st
    _seed(db, datetime(2026, 10, 27, 4, 0, tzinfo=timezone.utc), "ALLOW", "ts-7d-2")

    series = get_timeseries(db, range_key="7d", bucket="day", tz_name="Asia/Dhaka", now=NOW_UTC)

    assert len(series.buckets) == 7
    assert series.buckets[0].start.date().isoformat() == "2026-10-21"
    assert series.buckets[0].total == 1
    assert series.buckets[0].blocked == 1
    assert series.buckets[-1].start.date().isoformat() == "2026-10-27"
    assert series.buckets[-1].total == 1


def test_totals_match_bucket_sum(db):
    for index in range(5):
        _seed(db, datetime(2026, 10, 27, 6, index, tzinfo=timezone.utc), "BLOCK", f"tot-{index}")

    series = get_timeseries(db, range_key="today", bucket="hour", tz_name="Asia/Dhaka", now=NOW_UTC)

    assert series.totals.total == sum(bucket.total for bucket in series.buckets)
    assert series.totals.blocked == sum(bucket.blocked for bucket in series.buckets)
    assert series.totals.total == 5


def test_timeseries_endpoint_requires_auth_and_validates_timezone(client, test_admin):
    assert client.get("/api/v1/activity/timeseries").status_code == 401

    login = client.post(
        "/api/v1/auth/login", data={"username": "testadmin", "password": "testpassword"}
    )
    headers = {"Authorization": f"Bearer {login.json()['access_token']}"}

    assert client.get(
        "/api/v1/activity/timeseries", params={"tz": "Mars/Olympus"}, headers=headers
    ).status_code == 400
    assert client.get(
        "/api/v1/activity/timeseries", params={"range": "30d"}, headers=headers
    ).status_code == 422

    ok = client.get(
        "/api/v1/activity/timeseries",
        params={"range": "today", "bucket": "hour", "tz": "Asia/Dhaka"},
        headers=headers,
    )
    assert ok.status_code == 200
    assert len(ok.json()["buckets"]) == 24


def test_timeseries_with_hourly_activity_aggregates(db):
    # 08:00 UTC == 14:00 Dhaka time
    agg = HourlyActivityAggregate(
        hour_start=datetime(2026, 10, 27, 8, 0, tzinfo=timezone.utc),
        total_queries=1500,
        blocked_queries=20,
        created_at=NOW_UTC,
        updated_at=NOW_UTC,
    )
    db.add(agg)

    # 1 discrete BLOCK in ActivityEvent, 0 ALLOW events stored
    _seed(db, datetime(2026, 10, 27, 8, 30, tzinfo=timezone.utc), "BLOCK", "ts-block-only")

    series = get_timeseries(db, range_key="today", bucket="hour", tz_name="Asia/Dhaka", now=NOW_UTC)

    bucket = series.buckets[14]
    assert bucket.start.hour == 14
    assert bucket.total == 1500
    assert bucket.blocked == 20
    assert bucket.allowed == 1480
    assert series.totals.total == 1500
    assert series.totals.blocked == 20
    assert series.totals.allowed == 1480

