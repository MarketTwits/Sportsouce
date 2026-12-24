import unittest

from image_report import report


class ImageReportTest(unittest.TestCase):
    def test_transport_stages_are_separate_from_image_delivery(self):
        actual = report("""request id=2 slot=1 key=3
queue call=1 kind=preview us=800
dns call=1 kind=preview us=7000
tls call=1 kind=preview us=9500
ttfb call=1 kind=preview us=25000
response_wait call=1 kind=preview us=6000
network id=2 code=200 bytes=640 us=30000 headers_us=26000 outcome=ok
result id=2 us=30500 source=NETWORK width=48 height=32
""".splitlines())
        self.assertEqual(1, actual["transfers"])
        for key, ms in {"queue": 0.8, "dns": 7, "tls": 9.5, "ttfb": 25, "response_wait": 6}.items():
            self.assertEqual(ms, actual["durations"][key]["median_ms"])


    def test_consumers_share_a_variant_but_only_network_events_count_bytes(self):
        actual = report("""--------- beginning of main
visible slot=1
request id=2 slot=1 key=3
request id=4 slot=5 key=3
network id=2 code=200 bytes=7001 us=5000 headers_us=200 outcome=cancel
result id=2 us=5500 source=cancel
left slot=1 first=false
visible slot=5
network id=4 code=200 bytes=9000 us=7000 headers_us=300 outcome=ok
decode id=4 us=90
result id=4 us=7200 source=NETWORK width=96 height=64
first slot=5 us=7250 preview=false
final slot=5 us=7250
request id=7 slot=6 key=3
result id=7 us=9 source=MEMORY_CACHE width=96 height=64
""".splitlines())
        self.assertEqual((3, 1, 2), (actual["consumers"], actual["variants"], actual["transfers"]))
        self.assertEqual(16001, actual["body_bytes"])
        self.assertEqual(7001, actual["cancelled_body_bytes"])
        self.assertEqual([dict(key="3", attempts=2, cancellations=1, bytes=16001,
                               cancelled_bytes=7001)], actual["repeated_transfers"])
        self.assertEqual(1, actual["left_before_final"])
        self.assertEqual(0, actual["still_visible_without_final"])
        self.assertEqual(7.25, actual["durations"]["first"]["median_ms"])

    def test_reconnection_counts_only_existing_slots_and_resets_after_second_loss(self):
        actual = report("""connection online=false generation=1 at_us=0
visible slot=1 at_us=1
visible slot=2 at_us=2
visible slot=3 at_us=3
request id=1 slot=1 key=1 at_us=4
connection online=true generation=2 at_us=100
left slot=3 first=false at_us=111
visible slot=3 at_us=113
final slot=3 us=8 at_us=121
final slot=1 us=2000099 at_us=2000100
connection online=false generation=2 at_us=3000000
connection online=true generation=3 at_us=4000000
final slot=2 us=4499998 at_us=4500000
""".splitlines())
        first, second = actual["restorations"]
        self.assertEqual((3, 1, 1), (first["visible"], first["left"], first["unfinished"]))
        self.assertEqual([2000], first["final_ms"])
        self.assertEqual(0, first["loaded_by_s"]["1"])
        self.assertEqual(1, first["loaded_by_s"]["3"])
        self.assertEqual([500], second["final_ms"])
        self.assertEqual(1, second["visible"])

    def test_pending_photo_is_not_a_zero_millisecond_success(self):
        actual = report(["visible slot=1", "request id=2 slot=1 key=3"])
        self.assertEqual(1, actual["unfinished_requests"])
        self.assertEqual(1, actual["still_visible_without_final"])
        self.assertIsNone(actual["durations"]["final"]["median_ms"])
        with self.assertRaises(ValueError):
            report([])


if __name__ == "__main__":
    unittest.main()
