# Elektron Net: `elektron-net-mobile` Release m0.2.2

- **Version:** m0.2.2
- **Date:** December 11, 2026
- **Audience:** Testers, maintainers and users who want to know what a release added
- **Reference implementation:** [`elektron-net-mobile`](https://github.com/kutlusoy/elektron-net-mobile) `app/`, release names look like `v<node version>-m0.2.2` (see `guideline-distribution-and-signing.md` section 8.1)
- **See also:** [`CHANGELOG-Release-m0.2.1.md`](./CHANGELOG-Release-m0.2.1.md)
- **Website:** https://elektron-net.org | **X:** @elektronnet, @kutlusoy | **Telegram:** @elektronnet

This file lists the features this release added. Corrections are not listed.

---

**Status:** in preparation, branch `m0.2.2`. It continues from `m0.2.1`, the wallet version is 0.2.2.

## Mainnet or Testnet4

- Settings has a new card "Network" with the choice Mainnet or Testnet4. Mainnet is the default. A new installation asks on the first screen which network to start with.
- Each network has its own wallets, node data, ports and settings, so nothing of one network shows in the other. Switching stops the node and restarts the app on the other network, a switch back shows the wallets again.
- Testnet4 uses the address prefix `tbe` and the ports 48333 (P2P) and 48332 (RPC), with the red theme and the permanent TESTNET bar.
- The separate testnet app (`org.elektronnet.mobiletestnet`) stays fixed on Testnet4 and offers no choice.

## Units of a test network

- On Testnet4 every unit carries a t in front: tELEK, tmELEK, tbit and tlep, in balances, history, Send, Receive, the unit choice and notifications, so test coins are not mistaken for real ones. The explanations next to the unit choice (the names, the conversion table and the hint) use the same prefix. Mainnet keeps ELEK, mELEK, bit and lep.

## Peers by address

- Peers can be added by host name or IPv4 address (with an optional port) next to the onion and I2P addresses. Settings has a new card "Peers by address" with the list, an entry field and a remove button for each entry.
- Testnet4 starts with `testnet4.phtn.space` in the list. The list belongs to the user: once an entry is removed or added, the list is kept as saved.

## Test networks without blocks

- A test network that has no blocks yet, or none for days, counts as synchronized as soon as the node has peers and all headers, although the node still reports the initial block download. Wallets can be created, restored and used on an empty Testnet4.

## Pre-releases are easy to tell apart

- The launcher icon of a pre-release (package ending in `.nightly`) is amber, so it is not mistaken for the release app next to it. Pre-releases have their own package name and data, a release is never replaced by one.
