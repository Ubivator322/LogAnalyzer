from pathlib import Path

import pytest


@pytest.fixture
def sample_log() -> Path:
    return Path(__file__).resolve().parents[1] / "data" / "logs_events_sample.log"
