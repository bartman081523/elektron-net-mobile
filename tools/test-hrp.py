#!/usr/bin/env python3
"""Regression test for the address prefixes (Bech32 HRP) of this line.

The node switched its test networks from Bitcoin's `tb`/`bcrt` to Elektron's own
`tbe`/`rbe`. If one of the four copies of that value drifts, the app still
builds, installs and then refuses the addresses of its own bundled node — the
send flow fails with `SendException(ForeignNetwork)` while everything looks
healthy. That is exactly what happened on run 48965594513 in the sibling DEX
repository, where the prefix fix had never been carried over.

The check pins every place that names a prefix to one value.

Run with:  python3 -I tools/test-hrp.py
"""

import json
import pathlib
import re
import sys

BASE = pathlib.Path(__file__).resolve().parent.parent
GRADLE = BASE / "app" / "build.gradle.kts"
ADDRESS_CHECK = BASE / "app" / "src" / "main" / "java" / "org" / "elektronnet" / "mobile" / "wallet" / "AddressCheck.kt"
SANITIZER = BASE / "app" / "src" / "main" / "java" / "org" / "elektronnet" / "mobile" / "node" / "LogSanitizer.kt"
CONTRACT = BASE / "native-build" / "contract" / "contract.json"

EXPECTED_TESTNET = "tbe"
EXPECTED_REGTEST = "rbe"
BITCOIN_PREFIXES = ("tb", "bcrt")

failures = []


def check(name, condition, detail=""):
    if condition:
        print(f"ok   {name}")
    else:
        print(f"FAIL {name}{': ' + detail if detail else ''}")
        failures.append(name)


def strip_comments(text):
    """Drop whole-line // comments so a rule is checked against code, not prose."""
    return "\n".join(
        line for line in text.splitlines() if not line.lstrip().startswith("//")
    )


def flavor_block(text, name):
    """The `create("<name>") { ... }` block of the product flavors."""
    start = text.find(f'create("{name}")')
    if start < 0:
        return ""
    depth = 0
    for i in range(start, len(text)):
        if text[i] == "{":
            depth += 1
        elif text[i] == "}":
            depth -= 1
            if depth == 0:
                return text[start : i + 1]
    return ""


def main():
    missing = [p.name for p in (GRADLE, ADDRESS_CHECK, SANITIZER, CONTRACT) if not p.exists()]
    if missing:
        print(f"FAIL missing source files: {', '.join(missing)}", file=sys.stderr)
        return 1

    gradle = strip_comments(GRADLE.read_text(encoding="utf-8"))
    address_check = strip_comments(ADDRESS_CHECK.read_text(encoding="utf-8"))
    sanitizer = strip_comments(SANITIZER.read_text(encoding="utf-8"))
    contract = json.loads(CONTRACT.read_text(encoding="utf-8"))

    # 1. The flavor constants the app runs with.
    tnet = flavor_block(gradle, "tnet")
    hrp = re.search(r'"BECH32_HRP"\s*,\s*"\\"([a-z0-9]+)\\""', tnet)
    check(
        "the tnet flavor announces the node's testnet prefix",
        hrp is not None and hrp.group(1) == EXPECTED_TESTNET,
        f'BECH32_HRP={hrp.group(1) if hrp else "not found"}',
    )
    mainnet = flavor_block(gradle, "mainnet")
    main_hrp = re.search(r'"BECH32_HRP"\s*,\s*"\\"([a-z0-9]+)\\""', mainnet)
    check(
        "the mainnet flavor keeps the mainnet prefix",
        main_hrp is not None and main_hrp.group(1) == "be",
        f'BECH32_HRP={main_hrp.group(1) if main_hrp else "not found"}',
    )

    # 2. The default `AddressCheck` the testnet flavor builds.
    default = re.search(r'hrp: String = if \(testnet\) "([a-z0-9]+)" else', address_check)
    check(
        "AddressCheck defaults to the node's testnet prefix",
        default is not None and default.group(1) == EXPECTED_TESTNET,
        f'default={default.group(1) if default else "not found"}',
    )

    # 3. The log sanitizer must know both prefixes, or it leaks addresses into logs.
    for prefix in (EXPECTED_TESTNET, EXPECTED_REGTEST):
        check(
            f"the log sanitizer redacts {prefix}1 addresses",
            prefix in sanitizer,
            "a prefix missing from the regex leaves addresses in the log",
        )

    # 4. The contract check compares the node against this file before building.
    check(
        "the contract expects the node's regtest prefix",
        contract.get("regtest_hrp") == EXPECTED_REGTEST,
        f'regtest_hrp={contract.get("regtest_hrp")}',
    )

    # 5. Via negativa: Bitcoin's prefixes must not appear as this network's own
    #    value. They stay legal as *foreign* input (the app names them when it
    #    rejects an address), so the check looks at the places that define the
    #    network, not at the classification tests.
    offenders = []
    for label, text in (("the tnet flavor", tnet), ("AddressCheck's default", address_check)):
        for prefix in BITCOIN_PREFIXES:
            if f'"{prefix}"' in text:
                offenders.append(f"{label} names {prefix}")
    check(
        "no testnet path still uses Bitcoin's prefixes as its own value",
        not offenders,
        "; ".join(offenders),
    )

    if failures:
        print(f"{len(failures)} check(s) failed", file=sys.stderr)
        return 1
    print("all checks passed")
    return 0


if __name__ == "__main__":
    sys.exit(main())
