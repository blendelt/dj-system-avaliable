from crate_sequencer.camelot import CamelotKey
from crate_sequencer.model import TrackFeatures
from crate_sequencer.optimizer import CostModel, SetOptimizer, Weights
from crate_sequencer.scoring import evaluate


def track(energy, bpm, key):
    return TrackFeatures(energy=energy, bpm=bpm, key=CamelotKey.parse(key))


def test_follows_a_rising_energy_curve():
    tracks = [track(9, 124, "8A"), track(3, 120, "8A"), track(6, 122, "8A")]
    order = SetOptimizer().sequence(tracks, [3, 6, 9])
    assert order == [1, 2, 0]


def test_breaks_energy_ties_with_harmonic_mixing():
    # duas faixas de mesma energia no meio: a que casa com o tom vizinho deve ficar ao lado dele
    tracks = [track(4, 122, "8A"), track(6, 122, "3B"), track(6, 122, "9A"), track(8, 122, "9A")]
    order = SetOptimizer().sequence(tracks, [4, 6, 6, 8])
    assert order[0] == 0 and order[-1] == 3
    assert order.index(2) in (1, 2)
    report = evaluate(order, tracks, [4, 6, 6, 8])
    assert report.transitions[0].quality.value in ("smooth", "ok")


def test_never_worse_than_input_order_and_is_a_permutation():
    tracks = [
        track(5, 126, "4A"), track(8, 128, "11B"), track(2, 118, "6A"), track(7, 124, "5A"),
        track(9, 130, "12B"), track(3, 120, "7A"), track(6, 125, "4B"), track(4, 122, "6B"),
    ]
    targets = [2, 3, 4, 5, 6, 7, 8, 9]
    order = SetOptimizer().sequence(tracks, targets)
    model = CostModel(tracks, targets, Weights())
    assert sorted(order) == list(range(len(tracks)))
    assert model.total(order) <= model.total(list(range(len(tracks))))


def test_handles_missing_metadata_and_single_track():
    assert SetOptimizer().sequence([track(None, None, None)], [5]) == [0]
    tracks = [track(None, None, None), track(7, None, "2A")]
    assert sorted(SetOptimizer().sequence(tracks, [4, 8])) == [0, 1]


def test_score_is_high_for_a_perfect_set_and_low_for_a_chaotic_one():
    smooth = [track(3, 120, "8A"), track(5, 121, "9A"), track(7, 122, "10A")]
    chaotic = [track(9, 100, "1A"), track(1, 140, "7B"), track(9, 100, "1A")]
    targets = [3, 5, 7]
    assert evaluate([0, 1, 2], smooth, targets).score > 90
    assert evaluate([0, 1, 2], chaotic, targets).score < 40


def colored(energy, color):
    return TrackFeatures(energy=energy, bpm=124, key=CamelotKey.parse("8A"), color=color)


def test_follows_the_color_journey_when_energies_tie():
    # mesma energia em tudo: só a jornada de cores decide a ordem
    tracks = [colored(6, "red"), colored(6, "pink"), colored(6, "aqua"), colored(6, "purple")]
    journey = ["pink", "purple", "red", "aqua"]
    order = SetOptimizer().sequence(tracks, [6, 6, 6, 6], journey)
    assert [tracks[i].color for i in order] == journey


def test_without_journey_colors_do_not_change_the_order():
    tracks = [colored(9, "pink"), colored(3, "aqua"), colored(6, "red")]
    assert SetOptimizer().sequence(tracks, [3, 6, 9]) == [1, 2, 0]
    assert SetOptimizer().sequence(tracks, [3, 6, 9], [None, None, None]) == [1, 2, 0]


def test_color_mismatch_lowers_the_score():
    tracks = [colored(6, "pink"), colored(6, "red")]
    right = evaluate([0, 1], tracks, [6, 6], target_colors=["pink", "red"])
    wrong = evaluate([1, 0], tracks, [6, 6], target_colors=["pink", "red"])
    assert right.score > wrong.score
