# 2. Email and In-App Notifications Instead of Push

Date: 2026-12-17

## Status

Accepted

## Context

Citizens need to know when the status of their reports and projects changes (vote threshold reached, verification, manager approval, completion).

The mobile app is built with React Native and Expo. Push notifications rely on OS services (APNs on iOS, FCM on Android), which require:
- a custom native build,
- an Apple push key on iOS, which requires a paid Apple Developer Program account.

Most of the team tests on iPhones, so we could not demo push notifications without a paid account.

Options considered:
1. Push notifications via Expo Push Service.
2. Email only.
3. Email plus in-app notifications.

## Decision

In the initial version:
- **Email on status change** (handled by the Email Notifications component in the API),
- **In-app notifications**: a change log and badge on the "My items" tab, fetched from the API when opening the app.

Push notifications are deferred to a later iteration.

## Consequences

- Zero cost and works in Expo Go, making it easy to demonstrate.
- Users do not get lock-screen notifications — they learn about updates via email or by opening the app.
- Push can be added later without changing the architecture: add a new API component, integrate Expo Push Service, and store device tokens per user.
