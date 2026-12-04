import pytest

from crate_sequencer.camelot import CamelotKey
from crate_sequencer.costs import bpm_cost, energy_cost, harmonic_cost


@pytest.mark.parametrize("raw", ["", None, "13A", "0B", "8C", "Am"])
def test_rejects_invalid_notation(raw):
    assert CamelotKey.parse(raw) is None


def test_parses_and_wraps_the_wheel():
    assert CamelotKey.parse(" 8a ") == CamelotKey(8, True)
    assert CamelotKey(12, True).wheel_distance(CamelotKey(1, True)) == 1


def test_harmonic_rules():
    k = CamelotKey.parse
    assert harmonic_cost(k("8A"), k("8A")) == 0
    assert harmonic_cost(k("8A"), k("9A")) < harmonic_cost(k("8A"), k("10A")) < harmonic_cost(k("8A"), k("3A"))
    assert harmonic_cost(k("8A"), k("8B")) < harmonic_cost(k("8A"), k("9B"))
    assert harmonic_cost(None, k("8A")) == pytest.approx(0.5)


def test_bpm_and_energy_costs_are_normalized():
    assert bpm_cost(122, 122) == 0
    assert bpm_cost(120, 140) == 1
    assert 0 < bpm_cost(120, 123) < 1
    assert energy_cost(6, 6) == 0
    assert energy_cost(1, 10) == 1
