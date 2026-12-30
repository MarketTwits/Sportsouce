"""Read-only checks for Xcode schemes and resolved build settings."""
import argparse
import subprocess
import xml.etree.ElementTree as ET

from ios_config import ENVIRONMENTS, MODES, check_matrix, configuration, scheme

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("--scheme", choices=ENVIRONMENTS, help="Print only the scheme for this environment")
parser.add_argument("--mode", choices=MODES, help="Print the matching configuration instead of the scheme")
args = parser.parse_args()
if args.mode and not args.scheme:
    parser.error("--mode requires --scheme")
try:
    if args.scheme:
        print(configuration(args.scheme, args.mode) if args.mode else scheme(args.scheme))
    else:
        check_matrix()
        print("OK: iOS configurations")
except (ValueError, KeyError, OSError, subprocess.SubprocessError, ET.ParseError) as error:
    raise SystemExit(f"error: {error}")
