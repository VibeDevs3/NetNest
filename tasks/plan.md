# Implementation Plan: Box and parent sessions

## Overview
One active box session. Login, passcode change, and logout bump `session_epoch`. Tokens without the current epoch are rejected. Parent sign-out also ends the box session on the phone.

## Architecture Decisions
- No refresh-token store. One integer on `admins` is enough for a single-admin box.
- Cloud account and box passcode stay separate. Sign-out of the parent account clears the local box token.
- 8-day expiry stays. Revocation is the epoch, not a shorter timer.

## Task List
- [ ] Task 1: Epoch on the box token, logout endpoint, 401 for dead tokens
- [ ] Task 2: App logout calls the box, parent sign-out clears the box session

## Checkpoint
- [ ] Backend auth tests and Android auth unit tests
