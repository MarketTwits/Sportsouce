import unittest

from generate import commands


class VectorCommandsTest(unittest.TestCase):
    def test_flag_pole_uses_closed_subpath_origin(self):
        flag = 'M5 5a5 5 0 0 1 7 0a5 5 0 0 0 7 0v9a5 5 0 0 1-7 0a5 5 0 0 0-7 0zm0 16v-7'
        self.assertEqual(list(commands(flag))[-3:], [
            'close()', 'moveTo(5f, 21f)', 'verticalLineToRelative(-7f)',
        ])

    def test_relative_move_keeps_following_implicit_lines_relative(self):
        self.assertEqual(list(commands('M4 5h4v2m1 1 3 2zm-1-2')), [
            'moveTo(4f, 5f)', 'horizontalLineToRelative(4f)', 'verticalLineToRelative(2f)',
            'moveTo(9f, 8f)', 'lineToRelative(3f, 2f)', 'close()', 'moveTo(8f, 6f)',
        ])


if __name__ == '__main__':
    unittest.main()
