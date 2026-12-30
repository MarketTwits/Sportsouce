import unittest
from unittest.mock import patch

import check_framework as framework


def member(name, minimum, platform="IOSSIMULATOR"):
    return f"""SportSauceShared({name}):
Load command 1
      cmd LC_BUILD_VERSION
  cmdsize 24
 platform {platform}
    minos {minimum}
      sdk n/a
"""


class FrameworkTests(unittest.TestCase):
    def test_only_affected_simulator_needs_reassembly(self):
        icu = framework.ICU_MEMBER
        output = member("app.o", "15.0") + member(icu, "18.5") * 2
        self.assertEqual(framework.check_objects(output, "IOSSIMULATOR", "15.0"), (3, True))
        self.assertEqual(framework.check_objects(member(icu, "14.0"), "IOSSIMULATOR", "15.0"), (1, False))
        self.assertEqual(framework.check_objects(member(icu, "12.0", "IOS"), "IOS", "15.0"), (1, False))

    def test_rejects_newer_objects_wrong_platform_and_missing_metadata(self):
        for invalid in ("", "SportSauceShared(file.o):\n", member("file.o", "15.0.1"),
                        member("file.o", "18.5"), member("file.o", "14.0", "IOS"),
                        member(framework.ICU_MEMBER, "18.5", "IOS"), member(framework.ICU_MEMBER, "16.0")):
            with self.subTest(invalid=invalid), self.assertRaises(ValueError):
                framework.check_objects(invalid, "IOSSIMULATOR", "15.0")
        with self.assertRaisesRegex(ValueError, "other.o"):
            framework.check_objects(member(framework.ICU_MEMBER, "18.5") + member("other.o", "18.5"),
                                    "IOSSIMULATOR", "15.0")

    def test_rejects_unknown_icu_before_assembly(self):
        with patch("subprocess.check_output", return_value=b"changed"), patch("subprocess.run") as clang:
            with self.assertRaisesRegex(ValueError, "Unrecognized"):
                framework.simulator_icu("framework", "unused", "15.0", True)
            clang.assert_not_called()
